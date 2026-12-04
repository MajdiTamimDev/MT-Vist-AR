package com.mt3d.camera.model

import androidx.compose.ui.graphics.Color

enum class DisplayMode(val label: String, val subtitle: String) {
    MODE_3D("3D", "معاينة ثلاثية الأبعاد وتعديل خامات PBR"),
    MODE_AR("AR", "واقع معزز فوق الكاميرا مع تثبيت وظلال"),
    MODE_VR("VR", "تقسيم مجسّم للعين اليسرى واليمنى (IPD)"),
    MODE_3D_PLUS("3D+", "وضع عالي التفاصيل وتفاعل موسّع"),
    MODE_4D("4D", "محاكاة زمنية وفيزياء وصوت واهتزاز")
}

enum class SpecimenCategory(val label: String) {
    ANIMALS("الحيوانات"),
    INSECTS("الحشرات"),
    ROBOTS("الروبوتات"),
    CUSTOM_2D_3D("2D → 3D")
}

enum class InteractionAction(val label: String, val emoji: String, val wavKey: String) {
    IDLE("مستقر", "✨", "idle"),
    FEED("أكل", "🍎", "feed"),
    DRINK("شرب", "💧", "drink"),
    SHAKE("اهتزاز", "⚡", "shake"),
    TICKLE("دغدغة", "🪶", "tickle"),
    LISTEN("استماع", "👂", "listen")
}

enum class FoodDrinkItem(val label: String, val emoji: String, val isDrink: Boolean, val wavKey: String) {
    BERRIES("توت بري", "🍓", false, "feed"),
    FISH("سمك طازج", "🐟", false, "feed"),
    SPRING_WATER("ماء نبع", "💧", true, "drink"),
    DEW_DROP("قطرة ندى", "🥤", true, "drink")
}

enum class OrientationLockMode(val label: String) {
    AUTO("استدارة تلقائية"),
    LANDSCAPE("أفقي Landscape"),
    PORTRAIT("رأسي Portrait")
}

data class SpecimenItem(
    val id: String,
    val name: String,
    val scientificOrRole: String,
    val category: SpecimenCategory,
    val assetPath: String,
    val remoteRebuildEndpoint: String,
    val defaultScaleMeters: Float,
    val massKg: Float,
    val baseColor: Color,
    val roughness: Float,
    val metallic: Float,
    val wavAssetName: String
)

data class PhysicsState(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val velX: Float = 0f,
    val velY: Float = 0f,
    val rotX: Float = -14f,
    val rotY: Float = 24f,
    val rotZ: Float = 0f,
    val mouthOpenProgress: Float = 0f,
    val propOffsetX: Float = 0f,
    val propOffsetY: Float = 0f,
    val scaleFactor: Float = 1.0f,
    val ipdMeters: Float = 0.064f,
    val reactionMagnitude: Float = 0f
)

data class MaterialConfig(
    val tintColor: Color = Color(0xFF4F8CFF),
    val roughness: Float = 0.38f,
    val metallic: Float = 0.15f
)

data class MediaImportResult(
    val isValid: Boolean,
    val sourceLabel: String,
    val detectedFormat: String,
    val widthPx: Int,
    val heightPx: Int,
    val backgroundRemoved: Boolean,
    val depthMapGenerated: Boolean,
    val rebuiltOnline: Boolean,
    val meshVertexCount: Int,
    val message: String,
    val isError: Boolean = false
)

data class MainUiState(
    val currentScreen: String = "studio",
    val displayMode: DisplayMode = DisplayMode.MODE_AR,
    val orientationMode: OrientationLockMode = OrientationLockMode.AUTO,
    val selectedCategory: SpecimenCategory = SpecimenCategory.INSECTS,
    val specimens: List<SpecimenItem> = DefaultCatalog.specimens,
    val selectedSpecimen: SpecimenItem = DefaultCatalog.specimens.first(),
    val activeAction: InteractionAction = InteractionAction.IDLE,
    val selectedConsumable: FoodDrinkItem = FoodDrinkItem.BERRIES,
    val actionStatusText: String = "جاهز — فيزياء الفعل ورد الفعل نشطة",
    val physics: PhysicsState = PhysicsState(),
    val material: MaterialConfig = MaterialConfig(),
    val wavAudioEnabled: Boolean = true,
    val lastAudioEvent: String = "WAV PCM 48kHz جاهز",
    val isRebuildingOnline: Boolean = false,
    val isRecording: Boolean = false,
    val recordingSeconds: Int = 0,
    val lastCapturedPath: String? = null,
    val lastImportResult: MediaImportResult? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

object DefaultCatalog {
    val specimens: List<SpecimenItem> = listOf(
        SpecimenItem(
            id = "asian_lady_beetle",
            name = "Asian Lady Beetle",
            scientificOrRole = "Harmonia axyridis — حشرة مفصلية",
            category = SpecimenCategory.INSECTS,
            assetPath = "models/asian_lady_beetle.glb",
            remoteRebuildEndpoint = "https://api.sketchfab.com/v3/search?type=models&q=ladybird+3d",
            defaultScaleMeters = 0.18f,
            massKg = 0.25f,
            baseColor = Color(0xFFE64A33),
            roughness = 0.28f,
            metallic = 0.10f,
            wavAssetName = "insect_beetle.wav"
        ),
        SpecimenItem(
            id = "mallard_duck",
            name = "Mallard",
            scientificOrRole = "Anas platyrhynchos — طائر مائي",
            category = SpecimenCategory.ANIMALS,
            assetPath = "models/mallard_duck.glb",
            remoteRebuildEndpoint = "https://api.sketchfab.com/v3/search?type=models&q=mallard+duck+3d",
            defaultScaleMeters = 0.55f,
            massKg = 1.15f,
            baseColor = Color(0xFF1F8A70),
            roughness = 0.52f,
            metallic = 0.05f,
            wavAssetName = "animal_mallard.wav"
        ),
        SpecimenItem(
            id = "smart_robot",
            name = "MT Exo-Bot",
            scientificOrRole = "Autonomous 4D Unit — روبوت تفاعلي",
            category = SpecimenCategory.ROBOTS,
            assetPath = "models/smart_robot.glb",
            remoteRebuildEndpoint = "https://api.sketchfab.com/v3/search?type=models&q=robot+3d",
            defaultScaleMeters = 0.85f,
            massKg = 2.40f,
            baseColor = Color(0xFF3B82F6),
            roughness = 0.22f,
            metallic = 0.78f,
            wavAssetName = "robot_unit.wav"
        )
    )
}

