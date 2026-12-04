# MT-Vist AR — Implementation status (Build 14)

## Implemented in source
- Native Android application using Kotlin, Jetpack Compose, CameraX, ARCore/SceneView and Filament glTF loading.
- Persistent Auto/Land/Port orientation setting.
- Local and HTTPS asset import with a 100 MB cap, redirect protocol check, file inspection and GLB activation after validation.
- Structural checks for GLB 2.0 chunk bounds, preliminary glTF JSON checks, OBJ vertex/face checks and binary FBX signature checks.
- OBJ geometry converter to GLB 2.0: positions, polygon triangulation, positive/negative position indices, binary buffer, bounds, and GLB JSON/BIN chunks. Materials, UVs and normals are not preserved.
- Relief image export to height-field OBJ, followed by OBJ-to-GLB conversion; generated GLB is activated in the Filament viewer.
- Newton-style translational and rotational response driven by touch and linear-acceleration sensor input in the OpenGL preview.
- CameraX photo/video output configured for MT-Vist AR MediaStore albums.
- Generated 48 kHz / 16-bit PCM action cues; user-supplied WAV takes precedence when placed in `files/imports/<entity>_<action>.wav`.
- Unit tests for model inspection, interaction physics, GLB container and OBJ conversion.

## Explicit limitations — not represented as completed
- The bundled panda GLB has no skeletal rig/face blendshapes. True jaw, lip, eye and head skeletal animation requires a rigged animated GLB and an animation controller.
- Generated WAV cues are synthetic, not natural recordings. Natural creature/action sounds require licensed recordings.
- FBX is signature-validated only; it is not converted or rendered. Use a genuine FBX-to-glTF pipeline to support it.
- OBJ conversion preserves positions and faces only. MTL materials, UVs, textures, normals and animation are not carried over.
- Relief is a luminance-derived height field, not semantic background removal or AI depth estimation; it cannot infer hidden geometry.
- Stereo side-by-side preview is a basic dual-viewport effect, not certified headset tracking, lens distortion correction, IPD calibration or 6DoF VR.
- CameraX recording/photo save camera output only. They do not composite the live ARCore rendered scene into saved media.
- Build and on-device runtime validation must still be run in an Android SDK/Gradle environment.
