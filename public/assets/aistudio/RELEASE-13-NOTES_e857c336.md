# MT-Vist AR 2.3.4 — Build 13

- Added an in-app still-image relief mesh exporter. It creates a textured OBJ height field and companion MTL/PNG files.
- Added an import-screen action to generate relief assets from the currently selected image.
- Added custom WAV override support: place licensed recordings at `files/imports/<entity>_<action>.wav`; these play instead of generated synthetic cues.
- Rewrote implementation status to distinguish shipped source paths from unsupported runtime features.
- Existing GLB, glTF, OBJ and FBX inspection remains conservative; file validity is not the same as renderer compatibility.

## Important
This is a source release. The relief output is OBJ+MTL+PNG and requires an OBJ-capable renderer or conversion to GLB for display in the current SceneView pipeline. No claim is made that AI segmentation, natural sound recording, skeletal facial animation, full AR video compositing, or headset-grade VR is implemented.
