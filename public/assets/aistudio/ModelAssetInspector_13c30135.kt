package com.mt3d.camera

import java.io.File
import java.io.RandomAccessFile

/** File-level validation before an asset is admitted to the MT-Vist AR library. */
data class AssetInspection(val kind: String, val valid: Boolean, val summary: String)

object ModelAssetInspector {
    fun inspect(file: File): AssetInspection {
        if (!file.isFile || file.length() == 0L) return AssetInspection("unknown", false, "الملف فارغ أو غير صالح")
        return when (file.extension.lowercase()) {
            "glb" -> inspectGlb(file)
            "gltf" -> inspectGltf(file)
            "obj" -> inspectObj(file)
            "fbx" -> inspectFbx(file)
            "png", "jpg", "jpeg", "webp", "bmp" -> AssetInspection("image", true, "صورة مستوردة؛ يلزم إنشاء عمق/شبكة قبل تحويلها إلى مجسم")
            "wav" -> AssetInspection("audio", true, "ملف صوت مستورد")
            else -> AssetInspection("file", true, "تم حفظ الملف؛ نوعه لا يملك عارضاً مدمجاً حالياً")
        }
    }

    private fun inspectGlb(file: File): AssetInspection = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            require(raf.length() >= 20) { "GLB أقصر من رأس الملف" }
            val magic = ByteArray(4); raf.readFully(magic)
            require(String(magic, Charsets.US_ASCII) == "glTF") { "توقيع GLB غير صحيح" }
            val version = Integer.reverseBytes(raf.readInt())
            val declaredLength = Integer.toUnsignedLong(Integer.reverseBytes(raf.readInt()))
            require(version == 2) { "إصدار GLB غير مدعوم: $version" }
            require(declaredLength == raf.length()) { "طول GLB المعلن لا يطابق حجم الملف" }
            var offset = 12L
            var chunkIndex = 0
            var hasJson = false
            while (offset < declaredLength) {
                require(declaredLength - offset >= 8) { "رأس chunk غير مكتمل" }
                raf.seek(offset)
                val chunkLength = Integer.toUnsignedLong(Integer.reverseBytes(raf.readInt()))
                val chunkType = Integer.reverseBytes(raf.readInt())
                require(chunkLength % 4L == 0L) { "طول chunk غير محاذى إلى 4 بايت" }
                require(chunkLength <= declaredLength - offset - 8L) { "chunk يتجاوز نهاية الملف" }
                if (chunkIndex == 0) {
                    require(chunkType == 0x4E4F534A) { "أول chunk في GLB يجب أن يكون JSON" }
                    require(chunkLength > 0L && chunkLength <= 16L * 1024L * 1024L) { "حجم JSON غير مقبول" }
                    hasJson = true
                }
                offset += 8L + chunkLength
                chunkIndex++
            }
            require(offset == declaredLength && hasJson) { "بنية chunks في GLB غير مكتملة" }
            AssetInspection("glb", true, "GLB 2.0 سليم بنيوياً (${file.length()} بايت)؛ تم اجتياز فحص الرأس وحدود chunks ويمكن تمريره إلى محرك Filament.")
        }
    }.getOrElse { AssetInspection("glb", false, "ملف GLB غير صالح: ${it.message}") }

    private fun inspectGltf(file: File): AssetInspection = runCatching {
        require(file.length() <= 16L * 1024L * 1024L) { "ملف glTF JSON أكبر من 16 MB" }
        val json = file.inputStream().bufferedReader().use { it.readText() }
        require(json.trimStart().startsWith("{") && json.trimEnd().endsWith("}")) { "ملف glTF ليس JSON مكتملًا ظاهرياً" }
        require(Regex(""""asset"\s*:""").containsMatchIn(json)) { "حقل asset مفقود" }
        require(Regex(""""version"\s*:\s*"2\.""").containsMatchIn(json)) { "إصدار glTF 2.x غير معلن" }
        AssetInspection("gltf", true, "ملف glTF JSON؛ فحص أولي فقط. يجب إبقاء ملفات buffers/textures النسبية في مجلد الحزمة نفسه قبل العرض.")
    }.getOrElse { AssetInspection("gltf", false, "ملف glTF غير صالح: ${it.message}") }

    private fun inspectObj(file: File): AssetInspection = runCatching {
        var vertices = 0; var faces = 0
        file.bufferedReader().useLines { lines -> lines.forEach { line ->
            when { line.startsWith("v ") -> vertices++; line.startsWith("f ") -> faces++ }
        } }
        require(vertices >= 3 && faces >= 1) { "لا توجد رؤوس وأوجه كافية في OBJ" }
        AssetInspection("obj", true, "ملف OBJ سليم بنيوياً؛ يمكن تحويل هندسته (v/f) إلى GLB بواسطة محول MT-Vist AR. الخامات وUV والمواد لا تنتقل في التحويل الحالي.")
    }.getOrElse { AssetInspection("obj", false, "ملف OBJ غير صالح: ${it.message}") }

    private fun inspectFbx(file: File): AssetInspection = runCatching {
        val bytes = ByteArray(23)
        file.inputStream().use { require(it.read(bytes) >= 23) { "FBX قصير جداً" } }
        val signature = String(bytes, 0, 20, Charsets.US_ASCII)
        require(signature.startsWith("Kaydara FBX Binary")) { "يدعم الفاحص حالياً FBX الثنائي فقط" }
        AssetInspection("fbx", true, "ملف FBX ثنائي سليم من ناحية التوقيع؛ تم قبوله للاستيراد، لكن عرضه يتطلب تحويله إلى GLB لأن عارض Filament الحالي لا يقرأ FBX مباشرة.")
    }.getOrElse { AssetInspection("fbx", false, "ملف FBX غير صالح أو غير مدعوم: ${it.message}") }
}
