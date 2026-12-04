# MT-Vist AR 2.3.3 (Build 12)

## Source changes
- Stronger GLB file-length and chunk-boundary validation.
- Bounded preliminary glTF JSON validation for asset metadata and version 2.x.
- Invalid GLB imports cannot replace the selected model.
- HTTPS download validates a non-empty URL, final redirect scheme, allowed extension, and 100 MB limit.
- Touch dragging now applies impulses to the OpenGL primitive preview.
- Added regression tests for malformed GLB length and missing glTF asset metadata.

## Verification
- Standalone Kotlin compilation and execution passed for the model inspector and Newton interaction engine.
- Bundled Panda GLB passed the stricter structural inspector.
- Full Android Gradle tests, APK assembly, and physical-device QA have not been performed in this environment.

## Not claimed complete
This source does not implement skeletal feed/drink animation, natural recorded audio, head-tracked VR, OBJ/FBX rendering, image segmentation/relief, or AR compositing in saved recordings.
