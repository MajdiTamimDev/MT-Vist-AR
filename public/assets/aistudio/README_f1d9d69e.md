# MT-Vist AR

Android-native Kotlin + Jetpack Compose source for MT-Vist AR. The supplied source is not a Flutter project: its application UI and Android runtime are Kotlin/Compose.

## Build

Use JDK 17, Android SDK 36, and Gradle 8.13. The source archive intentionally does not include the Gradle wrapper JAR. From the project root with Gradle 8.13 installed:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

The GitHub Actions workflow installs Gradle 8.13 and Android SDK 36, runs unit tests, and uploads debug and unsigned release APKs.

## Current capabilities

- Compose UI and MT-Vist AR identity.
- Auto / Land / Port orientation preference.
- CameraX preview, photo capture and video recording in non-AR camera mode.
- SceneView / Filament GLB viewer and ARCore plane placement source.
- GLB structural validation and private-storage import.
- Newton-style impulse prototype and generated WAV cues.

## Release status

This is a development release candidate, not a certified final release. Read `IMPLEMENTATION_STATUS.md` for the exact implemented and missing functionality. ARCore, imported models, rotation, recording, and APK installation require physical-device QA. Store signing requires an owner-managed signing key.


## Source build 13
Version: **2.3.4 (13)**. The GitHub Actions workflow runs unit tests and produces debug and unsigned release APK artifacts. The release APK is not production-signed.

The 2.3.3 source pass tightens GLB/glTF validation, hardens HTTPS import extension handling, prevents invalid GLB selection, and adds drag interaction to the OpenGL preview. See `IMPLEMENTATION_STATUS.md` for boundaries and remaining work.


## Build 13 additions
- Image-to-relief textured OBJ generation from the import screen (OBJ + MTL + PNG companion files).
- User-provided WAV recordings override generated synthetic cues when named `<entity>_<action>.wav` in the app imports directory.
- Read `IMPLEMENTATION_STATUS.md` for strict capability boundaries. The relief output is not semantic segmentation and the current Filament viewer does not render OBJ directly.
