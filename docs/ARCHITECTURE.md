# MT-Vist AR Architecture

**Package (`applicationId`)**: `com.mtproducts.mt_vist_ar` (`namespace = "com.example"`)  
**Stack**: Native Android (Kotlin + Jetpack Compose Material 3 + CameraX + Three.js r128 WebGL2)

## Package Modules (`app/src/main/java/com/example/`)

| Module | Purpose |
| --- | --- |
| `core/EngineContracts.kt` | `Engine` lifecycle contract, `AppLogger` ring buffer, `ErrorManager`, `CoreRuntime.probeDeviceCapabilities()` |
| `camera/` & `ui/screens/ViewportScreen.kt` | CameraX preview, lens toggle (front/back), torch flash control, linear zoom, composite bitmap snapshot & H.264/MP4 recording |
| `image/ImageEditorEngine.kt` | Non-destructive image editor (`ImageEditSession` Undo/Redo, brightness, contrast, saturation, sharpen convolution, radial vignette, rotate/flip) |
| `ai/AiVisionEngine.kt` & `media/ImageCutoutEngine.kt` | 4-corner clustering segmentation, central saliency cutout, histogram percentile auto-enhancement, Sobel luminance depth estimation |
| `assets/ModelAssetInspector.kt` | Binary/text validation of GLB 2.0 chunks, glTF 2.x JSON, OBJ (`v`/`vt`/`vn`/`f`), binary FBX, STL, PLY, image, and WAV files |
| `assets/ObjToGlbConverter.kt` | Wavefront OBJ to standards-compliant GLB 2.0 converter preserving `POSITION`, `NORMAL`, `TEXCOORD_0`, indices, bounds, and PBR material |
| `assets/ReliefMeshExporter.kt` | Height-field mesh generator exporting `.obj` + `.mtl` + `.png` + `.glb` from edited bitmaps |
| `sensors/NewtonSensorBridge.kt` & `physics/ActionReactionPhysicsEngine.kt` | Linear acceleration sensor impulse bridge & deterministic spring-damper Newton 3rd-law kinematics |
| `sensors/VrHeadTracker.kt` | 3DoF VR head orientation (`TYPE_ROTATION_VECTOR` / `TYPE_GAME_ROTATION_VECTOR`) with recenter, stereo IPD, and barrel vignette |
| `engine4d/TemporalSceneTimeline.kt` | 4D playback timeline with play/pause, speed scaling (`0.5x/1x/2x`), keyframe cue triggers, and manual scrubbing |
| `audio/SoundEngine.kt` | 48 kHz / 16-bit PCM mono WAV cues + `files/imports/<entity>_<action>.wav` user override + stereo pan |
| `projects/ProjectManager.kt` | JSON serialization (`ProjectSerializer`), manual save/load/delete, and `autosave_scene.json` crash recovery |
| `media/GalleryStorage.kt` | Zero-permission scoped `MediaStore` persistence to `Pictures/MT-Vist AR` and `Movies/MT-Vist AR` |
| `ui/screens/*` & `ui/components/*` | Photographic UI (zero emojis), Dark/Light M3 theming, RTL/LTR localization (`AR`/`EN`/`FR`) |
