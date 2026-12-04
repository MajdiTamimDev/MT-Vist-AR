# MT-Vist AR 2.3.5 — Build 14

## Delivered in this source update
- Added an in-app Wavefront OBJ geometry to glTF Binary 2.0 converter.
- Supports vertex positions, polygon faces, positive and negative OBJ vertex indices, and polygon triangulation.
- Validates face references, finite coordinates, input file size, vertex count and triangle count.
- Emits a GLB 2.0 container with position and index accessors, correct buffer views, JSON/BIN chunks, alignment and bounding box metadata.
- Local OBJ imports and HTTPS OBJ imports now generate a companion GLB and activate that GLB in the existing Filament model path.
- Relief export now converts the generated OBJ to GLB and activates the result in the 3D/AR model path.
- Added converter tests for quads, negative indices, GLB header and invalid face references.
- Version: 2.3.5, versionCode 14.

## Converter scope
This converter deliberately preserves geometry only. It does not claim to preserve OBJ MTL materials, UV coordinates, textures, vertex normals, skeletons, animations or FBX data. It does not perform AI background segmentation or infer real hidden 3D geometry from a single image. The Relief output remains a luminance-derived height field.

## Still not implemented
- FBX conversion: requires a dedicated FBX parser/converter (not safe to fake by renaming or accepting a signature).
- Rigged face/jaw/head animation: the bundled panda GLB has no skeleton or facial blendshapes. Requires a rigged asset and animation clips.
- Natural animal voice recordings: synthetic cues remain a fallback; licensed recordings must be supplied.
- General-purpose AI background removal/depth estimation: no segmentation/depth model is bundled or integrated.
- Full VR headset support: current stereo view is not 6DoF tracking, lens distortion correction or IPD calibration.
- AR-composited capture: CameraX still saves camera-only video/photo; no rendered AR scene is composited into the recording.
- Android Gradle build and physical-device validation have not been run in this environment.
