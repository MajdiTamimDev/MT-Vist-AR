package com.example.projects

import android.content.Context
import com.example.model.OverlayConfig
import com.example.model.ViewMode
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SceneProject(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val entityId: String,
    val viewMode: ViewMode,
    val modelScale: Float = 1.0f,
    val tintHex: String = "#38BDF8",
    val roughness: Float = 0.40f,
    val metallic: Float = 0.15f,
    val overlayConfig: OverlayConfig = OverlayConfig(),
    val timelineSec: Float = 0f,
    val savedAtMs: Long = System.currentTimeMillis(),
    val notes: String = ""
)

object ProjectSerializer {
    fun toJson(project: SceneProject): String {
        val obj = JSONObject()
        obj.put("id", project.id)
        obj.put("name", project.name)
        obj.put("entityId", project.entityId)
        obj.put("viewMode", project.viewMode.jsName)
        obj.put("modelScale", project.modelScale.toDouble())
        obj.put("tintHex", project.tintHex)
        obj.put("roughness", project.roughness.toDouble())
        obj.put("metallic", project.metallic.toDouble())
        obj.put("timelineSec", project.timelineSec.toDouble())
        obj.put("savedAtMs", project.savedAtMs)
        obj.put("notes", project.notes)
        val ov = JSONObject().apply {
            put("holographicRing", project.overlayConfig.holographicRing)
            put("neonGrid", project.overlayConfig.neonGrid)
            put("starfield", project.overlayConfig.starfield)
            put("floorShadow", project.overlayConfig.floorShadow)
            put("rimGlow", project.overlayConfig.rimGlow)
            put("strongCutout", project.overlayConfig.strongCutout)
        }
        obj.put("overlayConfig", ov)
        return obj.toString(2)
    }

    fun fromJson(json: String): SceneProject {
        val obj = JSONObject(json)
        val ovObj = obj.optJSONObject("overlayConfig")
        val ov = if (ovObj != null) {
            OverlayConfig(
                holographicRing = ovObj.optBoolean("holographicRing", true),
                neonGrid = ovObj.optBoolean("neonGrid", true),
                starfield = ovObj.optBoolean("starfield", true),
                floorShadow = ovObj.optBoolean("floorShadow", true),
                rimGlow = ovObj.optBoolean("rimGlow", true),
                strongCutout = ovObj.optBoolean("strongCutout", false)
            )
        } else OverlayConfig()

        val modeStr = obj.optString("viewMode", "3d")
        val mode = ViewMode.entries.firstOrNull { it.jsName == modeStr } ?: ViewMode.MODE_3D
        return SceneProject(
            id = obj.optString("id", UUID.randomUUID().toString().take(8)),
            name = obj.optString("name", "Untitled Scene"),
            entityId = obj.optString("entityId", "panda"),
            viewMode = mode,
            modelScale = obj.optDouble("modelScale", 1.0).toFloat(),
            tintHex = obj.optString("tintHex", "#38BDF8"),
            roughness = obj.optDouble("roughness", 0.4).toFloat(),
            metallic = obj.optDouble("metallic", 0.15).toFloat(),
            overlayConfig = ov,
            timelineSec = obj.optDouble("timelineSec", 0.0).toFloat(),
            savedAtMs = obj.optLong("savedAtMs", System.currentTimeMillis()),
            notes = obj.optString("notes", "")
        )
    }
}

class ProjectManager(context: Context) {
    private val projectsDir = File(context.filesDir, "projects").apply { mkdirs() }
    private val autoSaveFile = File(context.filesDir, "autosave_scene.json")

    fun saveProject(project: SceneProject): File {
        val safeId = project.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(projectsDir, "$safeId.json")
        file.writeText(ProjectSerializer.toJson(project))
        return file
    }

    fun listProjects(): List<SceneProject> {
        return projectsDir.listFiles { _, name -> name.endsWith(".json") }
            ?.mapNotNull { file ->
                runCatching { ProjectSerializer.fromJson(file.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.savedAtMs }
            ?: emptyList()
    }

    fun deleteProject(projectId: String): Boolean {
        val safeId = projectId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val f = File(projectsDir, "$safeId.json")
        return if (f.exists()) f.delete() else false
    }

    fun writeAutoSave(project: SceneProject) {
        runCatching { autoSaveFile.writeText(ProjectSerializer.toJson(project)) }
    }

    fun readAutoSave(): SceneProject? {
        if (!autoSaveFile.isFile) return null
        return runCatching { ProjectSerializer.fromJson(autoSaveFile.readText()) }.getOrNull()
    }
}
