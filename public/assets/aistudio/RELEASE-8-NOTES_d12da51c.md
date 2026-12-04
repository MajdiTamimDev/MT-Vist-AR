# MT-Vist AR — source continuation 8

This continuation is based on the supplied v7 engine source. It preserves the existing Kotlin/Jetpack Compose Android project, the bundled panda GLB, SceneView/ARSceneView integration, CameraX capture/recording code, Newton interaction prototype, and generated WAV cue engine.

## Changes in this continuation
- Aligned the Android Gradle Plugin/Kotlin Compose plugin versions to 8.11.2 / 2.2.20 for the AGP 8 + compileSdk 36 + JVM 17 toolchain used by SceneView 4.18.0.
- Aligned the CI Gradle distribution to 8.13, and made CI run unit tests before assembling the debug APK.
- Added explicit Android 36 SDK installation in CI.
- Bumped app version to 2.2.0 (versionCode 8).
- Renamed the Android theme resource to `Theme.MTVistAR` and updated the manifest reference.
- Removed a duplicate coroutines dependency declaration.

## Verification boundary
The current editing container has Java 17 and Kotlin compiler but no Android SDK, no installed Gradle, and no network DNS access to download Gradle or Android dependencies. Therefore this archive has **not** been built into an APK here. The GitHub Actions workflow is prepared to perform the real Android build when this source is pushed to the repository; its result must be checked before calling the APK build verified.

## Functionality still not complete
- ARCore plane detection/placement and bundled GLB display are wired through SceneView 4.18.0 source, but have not been compiled or device-tested here.
- Imported local/online files are inspected and saved; OBJ/FBX conversion and a complete multi-format rendering pipeline are not implemented.
- VR is a basic stereoscopic preview, not calibrated headset rendering with head tracking/lens distortion.
- Feed/Drink is a viewport-level animation prototype; no skeletal mouth/head rig or animation-mixer binding exists.
- WAV cues are synthesized PCM tones, not natural recorded per-animal sounds.
- Background segmentation/true depth reconstruction and camera+3D composited recording remain unimplemented.
- Applied the panda-with-VR-headset artwork supplied in this conversation as the current launcher icon source; retained the child/panda composition as an alternate design reference.
