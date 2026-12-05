package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlutterDash
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CategoryId
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CyanNeon

object EntityIconMapper {
    fun iconForKey(iconKey: String): ImageVector = when (iconKey) {
        "animal_panda", "animal_lion", "animal_tiger", "animal_cheetah",
        "animal_bear", "animal_wolf", "animal_dog", "animal_golden",
        "animal_pug", "animal_horse", "animal_pony", "animal_goat",
        "animal_cat", "animal_hedgehog" -> Icons.Default.Pets
        "bird_duck", "bird_penguin", "bird_eagle", "bird_macaw" -> Icons.Default.FlutterDash
        "animal_dolphin", "marine_shark", "marine_octopus", "marine_turtle", "marine_anglerfish" -> Icons.Default.Water
        "dino_trex", "reptile_crocodile", "reptile_snake" -> Icons.AutoMirrored.Filled.DirectionsRun
        "dino_triceratops" -> Icons.Default.Shield
        "obj_lantern" -> Icons.Default.Lightbulb
        "obj_compass" -> Icons.Default.Explore
        "veh_sportscar" -> Icons.Default.DirectionsCar
        "veh_rover" -> Icons.Default.PrecisionManufacturing
        "space_earth" -> Icons.Default.Public
        "space_saturn" -> Icons.Default.AutoAwesome
        "space_rocket" -> Icons.Default.RocketLaunch
        "more_human" -> Icons.Default.AccessibilityNew
        "more_robot" -> Icons.Default.SmartToy
        "more_pyramid" -> Icons.Default.AccountBalance
        "custom_photo" -> Icons.Default.Image
        "custom_model" -> Icons.Default.ViewInAr
        "food_lettuce" -> Icons.Default.Spa
        "food_fruit", "food_carrot", "food_berry" -> Icons.Default.Restaurant
        "food_fish" -> Icons.Default.SetMeal
        "food_grain" -> Icons.Default.Grass
        "food_flora" -> Icons.Default.LocalFlorist
        "food_energy" -> Icons.Default.Bolt
        "drink_water", "drink_milk" -> Icons.Default.WaterDrop
        "drink_juice" -> Icons.Default.LocalDrink
        "item_lantern" -> Icons.Default.Lightbulb
        "item_compass" -> Icons.Default.Explore
        "item_plant" -> Icons.Default.Eco
        else -> Icons.Default.Toys
    }

    fun iconForCategory(category: CategoryId): ImageVector = when (category) {
        CategoryId.ANIMALS -> Icons.Default.Pets
        CategoryId.BIRDS -> Icons.Default.FlutterDash
        CategoryId.MARINE -> Icons.Default.Waves
        CategoryId.DINOSAURS -> Icons.Default.Terrain
        CategoryId.VEHICLES -> Icons.Default.RocketLaunch
        CategoryId.MORE -> Icons.Default.SmartToy
    }
}

@Composable
fun PhotoAssetThumb(
    photoAssetPath: String?,
    fallbackIconKey: String,
    contentDescription: String,
    size: Dp = 28.dp,
    borderColor: Color = CyanNeon,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(CardSurfaceElevated)
            .border(1.dp, borderColor.copy(alpha = 0.72f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoAssetPath.isNullOrBlank()) {
            AsyncImage(
                model = "file:///android_asset/$photoAssetPath",
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            VectorSpeciesThumb(iconKey = fallbackIconKey, accentColor = borderColor)
        }
    }
}

@Composable
private fun VectorSpeciesThumb(iconKey: String, accentColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f

        when {
            iconKey == "bird_duck" -> {
                // Distinct Mallard Duck silhouette with emerald head, white collar, yellow bill
                drawOval(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(w * 0.14f, h * 0.44f),
                    size = Size(w * 0.62f, h * 0.36f)
                )
                drawCircle(
                    color = Color(0xFF10B981),
                    radius = w * 0.18f,
                    center = Offset(w * 0.62f, h * 0.32f)
                )
                val bill = Path().apply {
                    moveTo(w * 0.74f, h * 0.29f)
                    lineTo(w * 0.94f, h * 0.34f)
                    lineTo(w * 0.75f, h * 0.39f)
                    close()
                }
                drawPath(bill, color = Color(0xFFF59E0B))
            }
            iconKey == "bird_penguin" -> {
                drawOval(color = Color(0xFF0F172A), topLeft = Offset(w * 0.24f, h * 0.14f), size = Size(w * 0.52f, h * 0.76f))
                drawOval(color = Color(0xFFF8FAFC), topLeft = Offset(w * 0.33f, h * 0.36f), size = Size(w * 0.34f, h * 0.46f))
                drawCircle(color = Color(0xFFF59E0B), radius = w * 0.08f, center = Offset(cx, h * 0.28f))
            }
            iconKey == "bird_eagle" || iconKey == "bird_macaw" -> {
                val mainCol = if (iconKey == "bird_macaw") Color(0xFFEF4444) else Color(0xFF92400E)
                val wing = Path().apply {
                    moveTo(w * 0.08f, h * 0.40f)
                    quadraticTo(cx, h * 0.15f, w * 0.92f, h * 0.40f)
                    quadraticTo(cx, h * 0.65f, w * 0.08f, h * 0.40f)
                    close()
                }
                drawPath(wing, color = mainCol)
                drawCircle(
                    color = if (iconKey == "bird_macaw") Color(0xFF38BDF8) else Color(0xFFFDE68A),
                    radius = w * 0.15f,
                    center = Offset(cx, h * 0.42f)
                )
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.07f, center = Offset(w * 0.66f, h * 0.42f))
            }
            iconKey == "marine_octopus" -> {
                drawCircle(color = Color(0xFFA855F7), radius = w * 0.26f, center = Offset(cx, h * 0.38f))
                for (i in -2..2) {
                    drawLine(
                        color = Color(0xFFC084FC),
                        start = Offset(cx + i * w * 0.09f, h * 0.56f),
                        end = Offset(cx + i * w * 0.14f, h * 0.88f),
                        strokeWidth = w * 0.08f,
                        cap = StrokeCap.Round
                    )
                }
            }
            iconKey == "marine_turtle" -> {
                drawOval(color = Color(0xFF10B981), topLeft = Offset(w * 0.20f, h * 0.24f), size = Size(w * 0.60f, h * 0.52f))
                drawOval(color = Color(0xFFF59E0B), topLeft = Offset(w * 0.28f, h * 0.32f), size = Size(w * 0.44f, h * 0.36f), style = Stroke(w * 0.06f))
                drawCircle(color = Color(0xFF34D399), radius = w * 0.11f, center = Offset(w * 0.80f, h * 0.50f))
            }
            iconKey == "marine_shark" || iconKey == "marine_anglerfish" -> {
                val col = if (iconKey == "marine_shark") Color(0xFF64748B) else Color(0xFF1D4ED8)
                drawOval(color = col, topLeft = Offset(w * 0.14f, h * 0.34f), size = Size(w * 0.72f, h * 0.34f))
                val fin = Path().apply {
                    moveTo(cx - w * 0.08f, h * 0.36f)
                    lineTo(cx + w * 0.04f, h * 0.12f)
                    lineTo(cx + w * 0.16f, h * 0.36f)
                    close()
                }
                drawPath(fin, color = col)
                if (iconKey == "marine_anglerfish") {
                    drawCircle(color = Color(0xFF38BDF8), radius = w * 0.09f, center = Offset(w * 0.82f, h * 0.22f))
                }
            }
            iconKey == "reptile_snake" -> {
                val snake = Path().apply {
                    moveTo(w * 0.16f, h * 0.72f)
                    cubicTo(w * 0.35f, h * 0.20f, w * 0.65f, h * 0.82f, w * 0.82f, h * 0.30f)
                }
                drawPath(snake, color = Color(0xFF22C55E), style = Stroke(width = w * 0.14f, cap = StrokeCap.Round))
                drawCircle(color = Color(0xFFFACC15), radius = w * 0.09f, center = Offset(w * 0.82f, h * 0.30f))
            }
            iconKey == "reptile_crocodile" -> {
                drawRoundRect(
                    color = Color(0xFF15803D),
                    topLeft = Offset(w * 0.10f, h * 0.42f),
                    size = Size(w * 0.80f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawCircle(color = Color(0xFF86EFAC), radius = w * 0.07f, center = Offset(w * 0.68f, h * 0.38f))
            }
            iconKey == "more_human" -> {
                drawCircle(color = Color(0xFFFDE68A), radius = w * 0.16f, center = Offset(cx, h * 0.24f))
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = Offset(cx - w * 0.16f, h * 0.42f),
                    size = Size(w * 0.32f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
            }
            iconKey == "food_lettuce" -> {
                drawCircle(color = Color(0xFF16A34A), radius = w * 0.32f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFF4ADE80), radius = w * 0.22f, center = Offset(cx - w * 0.06f, cy - h * 0.04f))
                drawCircle(color = Color(0xFFBBF7D0), radius = w * 0.11f, center = Offset(cx + w * 0.05f, cy))
            }
            iconKey == "drink_milk" -> {
                drawRoundRect(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(w * 0.30f, h * 0.20f),
                    size = Size(w * 0.40f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
                drawRect(color = Color(0xFF38BDF8), topLeft = Offset(w * 0.34f, h * 0.14f), size = Size(w * 0.32f, h * 0.10f))
            }
            iconKey == "animal_hedgehog" -> {
                drawCircle(color = Color(0xFF78350F), radius = w * 0.30f, center = Offset(cx - w * 0.04f, cy))
                drawCircle(color = Color(0xFFFDE68A), radius = w * 0.18f, center = Offset(w * 0.66f, cy + h * 0.06f))
            }
            iconKey == "animal_horse" || iconKey == "animal_pony" || iconKey == "animal_goat" -> {
                val coat = when (iconKey) {
                    "animal_pony" -> Color(0xFFC084FC)
                    "animal_goat" -> Color(0xFFE2E8F0)
                    else -> Color(0xFF92400E)
                }
                drawRoundRect(
                    color = coat,
                    topLeft = Offset(w * 0.18f, h * 0.42f),
                    size = Size(w * 0.56f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawRoundRect(
                    color = coat,
                    topLeft = Offset(w * 0.56f, h * 0.20f),
                    size = Size(w * 0.24f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
            }
            else -> {
                // Big cats / dogs / bears / wolf with expressive ears & snout
                val coat = when (iconKey) {
                    "animal_tiger" -> Color(0xFFF97316)
                    "animal_cheetah" -> Color(0xFFFBBF24)
                    "animal_bear" -> Color(0xFF78350F)
                    "animal_wolf" -> Color(0xFF94A3B8)
                    "animal_golden" -> Color(0xFFFBBF24)
                    "animal_pug" -> Color(0xFFFDE68A)
                    "animal_cat" -> Color(0xFFFB923C)
                    "animal_dog" -> Color(0xFFD97706)
                    else -> accentColor
                }
                drawCircle(color = coat, radius = w * 0.13f, center = Offset(w * 0.28f, h * 0.26f))
                drawCircle(color = coat, radius = w * 0.13f, center = Offset(w * 0.72f, h * 0.26f))
                drawCircle(color = coat, radius = w * 0.28f, center = Offset(cx, cy + h * 0.04f))
                drawCircle(color = Color(0xFF0F172A), radius = w * 0.08f, center = Offset(cx, cy + h * 0.12f))
            }
        }
    }
}
