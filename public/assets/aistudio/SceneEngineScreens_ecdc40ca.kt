package com.mt3d.camera

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.sceneview.SceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.ar.PlacementScene

/** Real Filament/glTF viewer. The bundled panda is an original low-poly GLB asset. */
@Composable
fun MTModel3DScene(modifier: Modifier = Modifier, modelLocation: String = "models/mt_panda.glb", retryToken: Int = 0) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    key(modelLocation, retryToken) {
        val model = rememberModelInstance(modelLoader, modelLocation)
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            SceneView(
                modifier = Modifier.fillMaxSize(),
                engine = engine,
                modelLoader = modelLoader
            ) {
                model?.let { instance ->
                    ModelNode(
                        modelInstance = instance,
                        scaleToUnits = 0.85f,
                        autoAnimate = true
                    )
                }
            }
            if (model == null) CircularProgressIndicator(color = Color(0xFF16B9FF))
        }
    }
}

/** Real ARCore plane detection and tap-to-place, using the same bundled GLB asset. */
@Composable
fun MTARPlacementScene(modifier: Modifier = Modifier, modelLocation: String = "models/mt_panda.glb", retryToken: Int = 0) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    key(modelLocation, retryToken) {
        val model = rememberModelInstance(modelLoader, modelLocation)
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            PlacementScene(
                modifier = Modifier.fillMaxSize(),
                engine = engine,
                modelLoader = modelLoader,
                onPlaced = { anchor ->
                    AnchorNode(anchor = anchor) {
                        model?.let { instance ->
                            ModelNode(
                                modelInstance = instance,
                                scaleToUnits = 0.45f,
                                isEditable = true,
                                autoAnimate = true
                            )
                        }
                    }
                }
            )
            if (model == null) CircularProgressIndicator(color = Color(0xFF16B9FF))
        }
    }
}
