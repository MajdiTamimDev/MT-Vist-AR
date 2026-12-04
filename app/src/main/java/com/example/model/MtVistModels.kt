package com.example.model

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    FR("fr", "Français", false)
}

enum class OrientationPref(val key: String) {
    AUTO("auto"),
    LANDSCAPE("land"),
    PORTRAIT("port")
}

enum class RenderQuality(val key: String, val pixelRatio: Float, val segments: Int) {
    LOW("low", 1.0f, 16),
    MEDIUM("medium", 1.5f, 28),
    HIGH("high", 2.0f, 44)
}

enum class ViewMode(val label: String, val jsName: String) {
    MODE_3D("3D", "3d"),
    VR("VR", "vr"),
    MODE_4D("4D", "4d"),
    AR("AR", "ar"),
    MODE_3D_PLUS("3D+", "3d_plus")
}

enum class MainTab {
    HOME,
    GALLERY,
    CAMERA,
    RECORD,
    VIEW_3D,
    VR,
    VIEW_4D,
    GAMES,
    FAVORITES,
    HELP,
    SETTINGS
}

enum class CategoryId {
    ANIMALS,
    DINOSAURS,
    OBJECTS,
    VEHICLES,
    SPACE,
    MORE
}

enum class InteractiveItemGroup {
    FOOD,
    DRINK,
    ITEMS
}

enum class EntityAction(val suffix: String) {
    BASE("base"),
    EAT("eat"),
    DRINK("drink"),
    SHAKE("shake"),
    TICKLE("tickle"),
    LISTEN("listen")
}

data class InteractiveItem(
    val id: String,
    val emoji: String,
    val group: InteractiveItemGroup,
    val nameAr: String,
    val nameEn: String,
    val nameFr: String,
    val colorHex: String
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> nameAr
        AppLanguage.EN -> nameEn
        AppLanguage.FR -> nameFr
    }
}

data class CatalogEntity(
    val id: String,
    val category: CategoryId,
    val emoji: String,
    val nameAr: String,
    val nameEn: String,
    val nameFr: String,
    val factAr: String,
    val factEn: String,
    val factFr: String,
    val mass: Float,
    val modelType: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val source: String = "procedural",
    val remoteUrl: String? = null,
    val localDataUri: String? = null
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> nameAr
        AppLanguage.EN -> nameEn
        AppLanguage.FR -> nameFr
    }

    fun localizedFact(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> factAr
        AppLanguage.EN -> factEn
        AppLanguage.FR -> factFr
    }
}

data class OverlayConfig(
    val holographicRing: Boolean = true,
    val neonGrid: Boolean = true,
    val starfield: Boolean = true,
    val floorShadow: Boolean = true,
    val rimGlow: Boolean = true,
    val strongCutout: Boolean = false
)

data class ProcessModalState(
    val visible: Boolean = false,
    val progress: Float = 0f,
    val title: String = "",
    val message: String = "",
    val errorMessage: String? = null,
    val canRetry: Boolean = false
)

data class SuccessModalState(
    val visible: Boolean = false,
    val title: String = "",
    val message: String = ""
)

data class GalleryMediaItem(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val isVideo: Boolean,
    val dateAddedSec: Long
)

data class AppSettings(
    val language: AppLanguage = AppLanguage.AR,
    val orientation: OrientationPref = OrientationPref.AUTO,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val quality: RenderQuality = RenderQuality.HIGH,
    val favoriteIds: Set<String> = setOf("panda", "trex", "earth")
)
