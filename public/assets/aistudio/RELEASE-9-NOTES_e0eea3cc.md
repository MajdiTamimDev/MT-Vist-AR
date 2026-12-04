# MT-Vist AR 2.3.0 — build 9

This continuation improves lifecycle cleanup, import stability, physics input validation, audio filename determinism, and CI release outputs.

## Build outputs
- Debug APK: installable test build (`applicationId` suffix `.debug`).
- Release APK: unsigned release artifact, intended for owner-controlled signing after QA.

## Build requirements
- JDK 17
- Android SDK platform 36 and build tools 36.0.0
- Gradle 8.13
- Android Gradle Plugin 8.11.2
- Kotlin 2.2.20
- SceneView / ARSceneView 4.18.0

## Important limitations
See `IMPLEMENTATION_STATUS.md`. In particular, this build does not yet contain skeletal Feed/Drink animation, full VR head tracking, image segmentation/relief generation, OBJ/FBX rendering, or AR camera+3D compositing. The workflow is configured but has not been executed in this offline workspace.
