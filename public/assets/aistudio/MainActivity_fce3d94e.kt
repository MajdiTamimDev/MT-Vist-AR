package com.mt3d.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream
import java.io.FileOutputStream
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF071329)
private val Panel = Color(0xE6172C50)
private val Blue = Color(0xFF16B9FF)
private val Violet = Color(0xFF8B5CFF)
private val Gold = Color(0xFFFFC247)
private val White = Color(0xFFF5F8FF)
private const val MAX_IMPORT_BYTES = 100L * 1024L * 1024L

private fun copyLimited(input: InputStream, target: File, maxBytes: Long = MAX_IMPORT_BYTES) {
    var total = 0L
    input.use { source -> FileOutputStream(target).use { output ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = source.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "الملف يتجاوز الحد المسموح (100 MB)" }
            output.write(buffer, 0, count)
        }
    } }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 14, 32)
        window.navigationBarColor = android.graphics.Color.rgb(5, 14, 32)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = getSharedPreferences("mt_vist_ar", MODE_PRIVATE)
        setContent { MTApp(prefs) }
    }
}

private data class CatalogEntry(val title: String, val subtitle: String, val emoji: String, val color: Color)
private val catalog = listOf(
    CatalogEntry("الحيوانات", "Animals", "🦁", Color(0xFF23B9A5)),
    CatalogEntry("الديناصورات 4D", "Dinosaurs", "🦖", Color(0xFFFF884D)),
    CatalogEntry("الأشياء 3D", "Objects", "🏠", Color(0xFF368BFF)),
    CatalogEntry("المركبات", "Vehicles", "🚗", Color(0xFFB56BFF)),
    CatalogEntry("الفضاء", "Space", "🚀", Color(0xFF18C9E8)),
    CatalogEntry("النباتات", "Plants", "🌿", Color(0xFF62C96B))
)

@Composable
private fun MTApp(prefs: android.content.SharedPreferences) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val wavAudio = remember { WavAudioEngine(context) }
    val preview3d = remember { ThreeDPreview(context) }
    DisposableEffect(wavAudio) { onDispose { wavAudio.release() } }
    var screen by remember { mutableStateOf("home") }
    var mode by remember { mutableStateOf("AR") }
    var orientation by remember { mutableStateOf(prefs.getString("orientation", "Auto") ?: "Auto") }
    var cameraPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var audioPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(catalog.first()) }
    var selectedItem by remember { mutableStateOf("🍎") }
    var actionText by remember { mutableStateOf("جاهز للتفاعل") }
    var importLabel by remember { mutableStateOf("لم يتم اختيار ملف") }
    var importedAssetInfo by remember { mutableStateOf("") }
    var importedModelLocation by remember { mutableStateOf("models/mt_panda.glb") }
    var importedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var urlText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("") }
    var scale by remember { mutableFloatStateOf(1f) }
    var itemInFlight by remember { mutableStateOf(false) }
    var flightTrigger by remember { mutableIntStateOf(0) }
    val itemFlightY by animateDpAsState(targetValue = if (itemInFlight) (-92).dp else 112.dp, animationSpec = tween(durationMillis = 620), label = "item-flight")

    LaunchedEffect(flightTrigger) {
        if (flightTrigger > 0) {
            itemInFlight = true
            delay(680)
            itemInFlight = false
        }
    }

    DisposableEffect(screen, preview3d) {
        if (screen == "studio") preview3d.onResume()
        onDispose { preview3d.onPause() }
    }
    LaunchedEffect(mode) { preview3d.setStereoEnabled(mode == "VR") }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        cameraPermission = result[Manifest.permission.CAMERA] == true
        audioPermission = result[Manifest.permission.RECORD_AUDIO] == true
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            scope.launch {
                busy = true
                val imported = withContext(Dispatchers.IO) {
                    runCatching {
                        val folder = File(context.filesDir, "imports").apply { mkdirs() }
                        val name = (uri.lastPathSegment ?: "imported_asset").substringAfterLast('/')
                        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val target = File(folder, "${System.currentTimeMillis()}_$safeName")
                        val input = context.contentResolver.openInputStream(uri) ?: error("تعذر فتح الملف")
                        try { copyLimited(input, target) } catch (error: Exception) { target.delete(); throw error }
                        val bitmap = BitmapFactory.decodeFile(target.absolutePath)
                        Triple(target, bitmap, ModelAssetInspector.inspect(target))
                    }
                }
                imported.onSuccess { (file, bitmap, inspection) ->
                    importLabel = file.name
                    importedBitmap = bitmap
                    importedAssetInfo = inspection.summary
                    if (inspection.valid && file.extension.equals("glb", true)) {
                        importedModelLocation = file.absolutePath
                    } else if (inspection.valid && file.extension.equals("obj", true)) {
                        runCatching {
                            val converted = ObjToGlbConverter.convert(file, File(file.parentFile, file.nameWithoutExtension + ".glb"))
                            importedModelLocation = converted.file.absolutePath
                            importedAssetInfo = "تم تحويل OBJ إلى GLB: ${converted.vertexCount} رأساً و${converted.triangleCount} مثلثاً. الخامات وUV غير منقولة."
                        }.onFailure { resultText = "تعذر تحويل OBJ: ${it.localizedMessage}" }
                    }
                    if (resultText.isBlank()) resultText = if (inspection.valid) "تم استيراد ${file.name}: ${inspection.summary}" else inspection.summary
                }.onFailure { resultText = "فشل استيراد الملف: ${it.localizedMessage}" }
                busy = false
                screen = "import"
            }
        }
    }

    LaunchedEffect(cameraPermission, screen, previewView, mode) {
        // ARCore owns the camera stream in AR mode; CameraX is bound only in non-AR modes.
        if (cameraPermission && screen == "studio" && mode != "AR") {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                runCatching {
                    val provider = providerFuture.get()
                    val pv = previewView ?: return@runCatching
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                    val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
                    val video = VideoCapture.withOutput(recorder)
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture, video)
                    imageCapture = capture
                    videoCapture = video
                }.onFailure { resultText = "تعذر تشغيل الكاميرا: ${it.localizedMessage}" }
            }, ContextCompat.getMainExecutor(context))
        } else {
            // Also unbind when leaving Studio, switching to AR, or losing permission.
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                runCatching { providerFuture.get().unbindAll() }
                imageCapture = null
                videoCapture = null
            }, ContextCompat.getMainExecutor(context))
            if (isRecording) {
                runCatching { recording?.stop() }
                recording = null
                isRecording = false
            }
        }
    }

    LaunchedEffect(orientation) {
        (context as? ComponentActivity)?.requestedOrientation = when (orientation) {
            "Land" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "Port" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun setOrientation(value: String) {
        orientation = value
        prefs.edit().putString("orientation", value).apply()
        (context as? ComponentActivity)?.requestedOrientation = when (value) {
            "Land" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "Port" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun capturePhoto() {
        val capture = imageCapture
        if (capture == null) { resultText = "الكاميرا غير جاهزة بعد."; return }
        val name = "MT-Vist-AR_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MT-Vist AR")
        }
        val options = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) { resultText = "تم حفظ الصورة في ألبوم MT-Vist AR" }
            override fun onError(exception: ImageCaptureException) { resultText = "فشل التقاط الصورة: ${exception.message}" }
        })
    }

    fun toggleRecording() {
        if (isRecording) { recording?.stop(); recording = null; isRecording = false; return }
        val vc = videoCapture ?: run { resultText = "الكاميرا غير جاهزة للتسجيل."; return }
        val name = "MT-Vist-AR_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MT-Vist AR")
        }
        val output = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
        var pending = vc.output.prepareRecording(context, output)
        if (audioPermission) pending = pending.withAudioEnabled()
        recording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> { isRecording = true; resultText = "بدأ تسجيل الفيديو" }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false; recording = null
                    resultText = if (!event.hasError()) "تم حفظ الفيديو في ألبوم MT-Vist AR" else "فشل حفظ الفيديو: ${event.error}"
                }
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, secondary = Violet, background = Navy, surface = Panel)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071329), Color(0xFF111C3B), Color(0xFF080D1D))))) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Header(onSettings = { screen = if (screen == "settings") "home" else "settings" }, onHome = { screen = "home" })
                when (screen) {
                    "studio" -> {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Auto", "Land", "Port").forEach { value ->
                                ModeChip(value, orientation == value) { setOrientation(value) }
                            }
                            Spacer(Modifier.weight(1f))
                            listOf("AR", "3D", "VR", "4D").forEach { value -> ModeChip(value, mode == value) { mode = value } }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF101A2C))) {
                            if (cameraPermission && mode == "AR") {
                                MTARPlacementScene(modifier = Modifier.fillMaxSize(), modelLocation = importedModelLocation)
                            } else if (cameraPermission && mode == "3D") {
                                MTModel3DScene(modifier = Modifier.fillMaxSize(), modelLocation = importedModelLocation)
                            } else if (cameraPermission) {
                                AndroidView(factory = { ctx -> PreviewView(ctx).also { it.scaleType = PreviewView.ScaleType.FILL_CENTER; it.implementationMode = PreviewView.ImplementationMode.COMPATIBLE; previewView = it } }, modifier = Modifier.fillMaxSize())
                            } else {
                                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CameraAlt, null, tint = Blue, modifier = Modifier.size(54.dp))
                                    Text("اسمح باستخدام الكاميرا لبدء العرض", color = White)
                                    Button(onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) }) { Text("منح الإذن") }
                                }
                            }
                            // VR/4D currently retain the native OpenGL interaction preview; AR and 3D use Filament models.
                            if (mode == "VR" || mode == "4D") {
                                AndroidView(factory = { preview3d }, modifier = Modifier.align(Alignment.Center).size((190 * scale).dp))
                            }
                            if (itemInFlight) Text(selectedItem, modifier = Modifier.align(Alignment.Center).offset(y = itemFlightY), fontSize = 38.sp)
                            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB80A1832)).padding(horizontal = 14.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${selected.emoji}  ${selected.title}", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (mode == "AR") "ARCore • اكتشاف الأسطح ووضع المجسم" else if (mode == "3D") "Filament • نموذج GLB أصلي" else "$mode • معاينة تفاعلية", color = Blue, fontSize = 10.sp)
                            }
                            Column(Modifier.align(Alignment.CenterEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SmallRound("＋") { scale = (scale + .1f).coerceAtMost(2.2f) }
                                SmallRound("－") { scale = (scale - .1f).coerceAtLeast(.5f) }
                                SmallRound("↻") { scale = 1f }
                            }
                            Text("MT-Vist AR  •  Explore • Interact • Learn", color = White, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
                        }
                        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(catalog) { entry -> CategoryCard(entry, selected == entry) { selected = entry } }
                        }
                        Text(actionText, color = Gold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("🍎", "🍓", "🐟", "🥕", "🌾", "💧", "🥤", "🏮", "🧭", "🪴").forEach { item ->
                                SmallRound(item, selectedItem == item) { selectedItem = item }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { preview3d.applyAction("Feed"); wavAudio.playEntitySound(selected.subtitle, "Feed"); flightTrigger++; actionText = "$selectedItem • حركة تفاعلية نحو المجسم" }, modifier = Modifier.weight(1f)) { Text("Feed") }
                            OutlinedButton(onClick = { preview3d.applyAction("Drink"); wavAudio.playEntitySound(selected.subtitle, "Drink"); flightTrigger++; actionText = "$selectedItem • تفاعل الشرب" }, modifier = Modifier.weight(1f)) { Text("Drink") }
                            OutlinedButton(onClick = { preview3d.applyAction("Shake"); wavAudio.playEntitySound(selected.subtitle, "Shake"); actionText = "استجابة فيزيائية للاهتزاز" }, modifier = Modifier.weight(1f)) { Text("Shake") }
                            OutlinedButton(onClick = { capturePhoto() }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.CameraAlt, null); Text("Photo") }
                            Button(onClick = { toggleRecording() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) Color(0xFFD83455) else Violet)) { Icon(Icons.Default.Videocam, null); Text(if (isRecording) "Stop" else "Record") }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { preview3d.applyAction("Tickle"); wavAudio.playEntitySound(selected.subtitle, "Tickle"); actionText = "استجابة دغدغة" }, modifier = Modifier.weight(1f)) { Text("Tickle") }
                            OutlinedButton(onClick = { preview3d.applyAction("Listen"); wavAudio.playEntitySound(selected.subtitle, "Listen"); actionText = "وضع الاستماع" }, modifier = Modifier.weight(1f)) { Text("Listen") }
                        }
                    }
                    "import" -> ImportPanel(importLabel, resultText + if (importedAssetInfo.isNotBlank()) "\n$importedAssetInfo" else "", urlText, importedBitmap, { urlText = it }, { filePicker.launch(arrayOf("*/*")) }, {
                        scope.launch {
                            busy = true; resultText = "جارٍ جلب الرابط..."
                            val fetched = withContext(Dispatchers.IO) {
                                runCatching {
                                    val rawUrl = urlText.trim()
                                    require(rawUrl.isNotBlank()) { "أدخل رابطاً أولاً" }
                                    val parsed = URL(rawUrl)
                                    require(parsed.protocol.equals("https", ignoreCase = true)) { "استخدم رابط HTTPS آمن" }
                                    val conn = (parsed.openConnection() as HttpURLConnection).apply {
                                        connectTimeout = 12000
                                        readTimeout = 30000
                                        instanceFollowRedirects = true
                                        requestMethod = "GET"
                                        setRequestProperty("User-Agent", "MT-Vist-AR/2.3.4")
                                    }
                                    try {
                                        conn.connect()
                                        require(conn.url.protocol.equals("https", ignoreCase = true)) { "تم رفض إعادة توجيه غير آمنة إلى HTTP" }
                                        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                                        if (conn.contentLengthLong > MAX_IMPORT_BYTES) error("الملف يتجاوز 100 MB")
                                        val finalUrl = conn.url
                                        val extension = finalUrl.path.substringAfterLast('.', "").lowercase(Locale.ROOT)
                                        require(extension in setOf("glb", "gltf", "obj", "fbx", "png", "jpg", "jpeg", "webp", "bmp", "wav")) {
                                            "امتداد الملف غير مدعوم للاستيراد"
                                        }
                                        val folder = File(context.filesDir, "imports").apply { mkdirs() }
                                        val fileName = finalUrl.path.substringAfterLast('/').ifBlank { "online_asset.$extension" }
                                            .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                        val target = File(folder, "${System.currentTimeMillis()}_$fileName")
                                        try {
                                            copyLimited(conn.inputStream, target)
                                            val inspection = ModelAssetInspector.inspect(target)
                                            if (!inspection.valid) error(inspection.summary)
                                            Triple(target, BitmapFactory.decodeFile(target.absolutePath), inspection)
                                        } catch (error: Exception) {
                                            target.delete()
                                            throw error
                                        }
                                    } finally {
                                        conn.disconnect()
                                    }
                                }
                            }
                            fetched.onSuccess { (file, bitmap, inspection) ->
                                importLabel = file.name
                                importedBitmap = bitmap
                                importedAssetInfo = inspection.summary
                                if (inspection.valid && file.extension.equals("glb", true)) {
                                    importedModelLocation = file.absolutePath
                                } else if (inspection.valid && file.extension.equals("obj", true)) {
                                    val converted = ObjToGlbConverter.convert(file, File(file.parentFile, file.nameWithoutExtension + ".glb"))
                                    importedModelLocation = converted.file.absolutePath
                                    importedAssetInfo = "تم تحويل OBJ إلى GLB: ${converted.vertexCount} رأساً و${converted.triangleCount} مثلثاً؛ دون نقل الخامات وUV."
                                }
                                resultText = "تم جلب الملف وحفظه محلياً: ${file.name}. ${inspection.summary}"
                            }.onFailure { resultText = "فشل الجلب: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                            busy = false
                        }
                    }, {
                        val image = importedBitmap
                        if (image == null) {
                            resultText = "اختر صورة أولاً لإنشاء مجسم Relief"
                        } else {
                            scope.launch {
                                busy = true
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        val folder = File(context.filesDir, "imports")
                                        val created = ReliefMeshExporter.export(image, folder, "relief_${System.currentTimeMillis()}")
                                        val converted = ObjToGlbConverter.convert(created.obj, File(folder, created.obj.nameWithoutExtension + ".glb"))
                                        created to converted
                                    }
                                }.onSuccess { (created, converted) ->
                                    importedModelLocation = converted.file.absolutePath
                                    importLabel = converted.file.name
                                    importedAssetInfo = "تم إنشاء Relief وتحويله إلى GLB قابل للعرض: ${converted.vertexCount} رأساً و${converted.triangleCount} مثلثاً."
                                    resultText = importedAssetInfo
                                }.onFailure { resultText = "فشل إنشاء المجسم: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                                busy = false
                            }
                        }
                    }) { screen = "home" }
                    "settings" -> SettingsPanel(orientation, ::setOrientation, { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) })
                    else -> HomePanel(onOpenStudio = { screen = "studio" }, onImport = { screen = "import" }, onSettings = { screen = "settings" }, onCategory = { selected = it; screen = "studio" })
                }
                if (resultText.isNotBlank() && screen != "import") Text(resultText, color = Gold, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                BottomNav(screen, { screen = it })
            }
        }
    }
}

@Composable private fun Header(onSettings: () -> Unit, onHome: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onHome) { Icon(Icons.Default.Home, null, tint = Blue) }
        Column(Modifier.weight(1f)) { Text("MT-Vist AR", color = White, fontSize = 22.sp, fontWeight = FontWeight.Black); Text("Explore • Interact • Learn", color = Blue, fontSize = 10.sp) }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null, tint = Gold) }
    }
}
@Composable private fun HomePanel(onOpenStudio: () -> Unit, onImport: () -> Unit, onSettings: () -> Unit, onCategory: (CatalogEntry) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF0755A4), Color(0xFF4E2E9D)))), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("🌍  🐼  🦖", fontSize = 42.sp); Text("اكتشف عالماً جديداً", color = White, fontSize = 22.sp, fontWeight = FontWeight.Black); Text("AR • VR • 3D • 4D", color = Gold) }
        }
        Spacer(Modifier.height(14.dp)); Text("استكشف الفئات", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        catalog.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) { row.forEach { CategoryCard(it, false) { onCategory(it) } } } }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onOpenStudio, modifier = Modifier.weight(1f)) { Text("ابدأ العرض") }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("استيراد نموذج") }
        }
    }
}
@Composable private fun CategoryCard(entry: CatalogEntry, selected: Boolean, onClick: () -> Unit) {
    Card(Modifier.width(142.dp).height(88.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF164E83) else Panel), border = BorderStroke(1.dp, if (selected) Blue else entry.color.copy(alpha = .55f))) {
        Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) { Text(entry.emoji, fontSize = 34.sp); Spacer(Modifier.width(8.dp)); Column { Text(entry.title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(entry.subtitle, color = Blue, fontSize = 9.sp) } }
    }
}
@Composable private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected, onClick, label = { Text(label, fontSize = 11.sp) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF14558A), selectedLabelColor = White))
}
@Composable private fun SmallRound(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(if (selected) Color(0xFF14558A) else Panel).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(text, color = White, fontSize = if (text.length > 2) 15.sp else 22.sp) }
}
@Composable private fun ImportPanel(file: String, result: String, url: String, bitmap: android.graphics.Bitmap?, onUrl: (String) -> Unit, onPick: () -> Unit, onFetch: () -> Unit, onRelief: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("استيراد الصور والنماذج", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) { Column(Modifier.padding(14.dp)) { Text("من الهاتف", color = White); Text(file, color = Blue, fontSize = 12.sp); Button(onClick = onPick) { Icon(Icons.Default.FolderOpen, null); Text("اختيار ملف") } } }
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) { Column(Modifier.padding(14.dp)) { Text("من رابط مباشر", color = White); OutlinedTextField(url, onUrl, modifier = Modifier.fillMaxWidth(), label = { Text("https://...") }, singleLine = true); Button(onClick = onFetch) { Icon(Icons.Default.CloudDownload, null); Text("جلب الرابط") } } }
        Text(result, color = Gold, fontSize = 12.sp)
        bitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "معاينة الصورة المستوردة", modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(RoundedCornerShape(16.dp))) }
        if (bitmap != null) OutlinedButton(onClick = onRelief, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.ViewInAr, null); Text("إنشاء مجسم Relief ثلاثي الأبعاد من الصورة") }
        Text("الصيغ المدعومة للقراءة: صور شائعة وملفات GLB / GLTF / OBJ / FBX. عرض النماذج ثلاثية الأبعاد الفعلي يحتاج محرك عرض مدمجاً، ولا تعتبر عملية الجلب وحدها عرضاً للمجسم.", color = White.copy(alpha = .7f), fontSize = 11.sp)
        OutlinedButton(onClick = onBack) { Text("عودة") }
    }
}
@Composable private fun SettingsPanel(orientation: String, onOrientation: (String) -> Unit, onPermissions: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("الإعدادات", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("اتجاه الشاشة", color = Blue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Auto", "Land", "Port").forEach { ModeChip(it, orientation == it) { onOrientation(it) } } }
        Button(onClick = onPermissions) { Icon(Icons.Default.Security, null); Text("أذونات الكاميرا والميكروفون") }
        Text("اسم ألبوم الوسائط: MT-Vist AR", color = White)
        Text("الإصدار 2.3.4 • MT-Vist AR • Android / Kotlin / Compose", color = White.copy(alpha = .65f), fontSize = 11.sp)
    }
}
@Composable private fun BottomNav(screen: String, navigate: (String) -> Unit) {
    NavigationBar(containerColor = Color(0xFF08142B)) {
        listOf(Triple("home", "الرئيسية", Icons.Default.Home), Triple("studio", "الكاميرا", Icons.Default.CameraAlt), Triple("import", "استيراد", Icons.Default.ViewInAr), Triple("settings", "الإعدادات", Icons.Default.Settings)).forEach { (route, label, icon) ->
            NavigationBarItem(selected = screen == route, onClick = { navigate(route) }, icon = { Icon(icon, null) }, label = { Text(label, fontSize = 9.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Color(0xFF153B63), unselectedIconColor = White.copy(alpha = .7f), unselectedTextColor = White.copy(alpha = .7f)))
        }
    }
}
