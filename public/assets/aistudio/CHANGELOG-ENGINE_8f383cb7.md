# Engine integration update

- Added SceneView 4.18.0 and ARSceneView 4.18.0, selected for compatibility with the project's AGP 8 / Kotlin 2.2 / JVM 17 line.
- Added an original low-poly panda GLB asset and verified its GLB v2 header and JSON chunk.
- Added a Filament-based 3D scene composable and an ARCore tap-to-place scene composable.
- Routed imported GLB / glTF content URIs into the model viewer and AR scene.
- Declared ARCore as optional and the AR camera hardware feature as optional.
- Updated Gradle / Kotlin / compile SDK / CI Gradle versions.
- Tightened the asset inspector's messages: OBJ and FBX are explicitly reported as not rendered by this pinned renderer rather than being marked as load-ready.
- Documented unimplemented / untested features rather than presenting them as complete.
