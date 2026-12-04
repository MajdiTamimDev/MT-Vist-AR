# MT-Vist AR — continued work log

## Added in this update
1. `NewtonInteractionEngine.kt`: mass-scaled impulse application, torque, damping, integration, and Feed/Drink/Shake/Tickle/Listen action profiles.
2. `ThreeDPreview.kt`: primitive responds to action impulses and linear acceleration sensor; VR mode renders a side-by-side pair with small eye offsets.
3. `WavAudioEngine.kt`: creates distinct cached WAV cues for entity/action at 48 kHz, mono, 16-bit PCM; uses MediaPlayer cleanup on completion/error.
4. `MainActivity.kt`: connects Feed/Drink/Shake/Tickle/Listen to physics/audio; animates the selected emoji once toward the viewport centre; bounds imports while streaming; retains model validation result.
5. `ModelAssetInspector.kt`: basic structural checks for GLB v2, glTF JSON, OBJ geometry records, and binary FBX signature.
6. `NewtonInteractionEngineTest.kt`: unit tests for impulse response and finite action state.

## Checks actually performed
- Parsed all Android XML files successfully.
- Compiled `NewtonInteractionEngine.kt` and `ModelAssetInspector.kt` with standalone Kotlin compiler.
- Ran a standalone Newton impulse smoke test successfully.
- Compiled `WavAudioEngine.kt` against minimal Android API stubs and generated a WAV file; verified its header as 48,000 Hz, 16-bit, mono.
- Full Android/Gradle compilation was not run because Gradle and the Gradle wrapper JAR are not installed in the working environment.

## Still not present
ARCore world tracking/anchors, GLB/GLTF/OBJ/FBX mesh rendering, true headset VR lens/head tracking, skeletal mouth animation, background segmentation/depth estimation, relief mesh creation, and camera-plus-3D compositing. The app does not claim these are complete.


## 2.3.3 / Build 12
- Strengthened GLB and glTF structural validation.
- Hardened HTTPS imports and active-model selection.
- Added direct drag interaction to the OpenGL primitive preview.
- Added regression tests for malformed model metadata.


## 2.3.4 / Build 13
- Added a textured image luminance-height relief OBJ exporter and import-screen action.
- Added custom WAV override convention for user-provided licensed recordings.
- Clarified implemented features versus limitations in IMPLEMENTATION_STATUS.md.
