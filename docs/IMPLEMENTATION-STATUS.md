# Implementation Status & Device Compatibility

## Implemented & Verified in Source + JVM Tests
- **Build & Packaging**: Kotlin + Jetpack Compose (`com.mtproducts.mt_vist_ar`), bundled fonts (`space_grotesk`, `plus_jakarta_sans`, `noto_sans_arabic`), local Three.js r128 runtime (`three.min.js`, `OrbitControls`, `GLTFLoader`, `OBJLoader`, `FBXLoader`, `fflate`), adaptive launcher icons.
- **Asset Validation & Conversion**: `ModelAssetInspector` (GLB, glTF, OBJ, FBX, STL, PLY, image, WAV), `ObjToGlbConverter` (OBJ with `v`/`vt`/`vn`/`f` -> GLB 2.0 with normals, UVs, and PBR), `ReliefMeshExporter` (OBJ+MTL+PNG+GLB).
- **Photo Studio & AI Vision**: `ImageEditorEngine` + `ImageEditSession` (Undo/Redo, brightness, contrast, saturation, sharpen, vignette, rotate, flip), `AiVisionEngine` (Sobel depth map + histogram auto-enhance), `ImageCutoutEngine` (4-corner clustering cutout).
- **VR / 3D+ / 4D / Physics / Audio / Projects**: `VrHeadTracker` (3DoF rotation vector + recenter + IPD + barrel vignette), `MaterialStyleConfig` (scale/roughness/metallic), `TemporalSceneTimeline`, `ActionReactionPhysicsEngine`, `SoundEngine` (48 kHz PCM + custom WAV override + stereo pan), `ProjectManager` (JSON save/load + auto-save).
- **Google Play Storage Compliance**: Zero prohibited broad media permissions; Photo Picker (`PickVisualMedia`), SAF (`OpenDocument`), and scoped `MediaStore` (`RELATIVE_PATH`) only.

## Hardware & Real-Device QA Notes
- **AR Plane Tracking**: Uses CameraX live overlay + Three.js Holographic Ring; hardware ARCore depth/plane anchoring requires physical Google Play Services for AR certification and live camera hardware testing.
- **VR Positional Tracking**: Uses Android `TYPE_ROTATION_VECTOR` for 3DoF head tracking + stereo aspect `0.5` rendering. Full 6DoF room-scale positional tracking requires external headset SLAM/OpenXR hardware not present in standard handheld sensors.
- **On-Device Optical / Audio Verification**: CameraX torch, front/back lens switching, live GLB/FBX rendering, and SoundPool playback require physical Android hardware verification beyond JVM unit tests.
