package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Explore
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
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.CategoryId

object EntityIconMapper {
    fun iconForKey(iconKey: String): ImageVector = when (iconKey) {
        "animal_panda", "animal_lion" -> Icons.Default.Pets
        "animal_dolphin" -> Icons.Default.Waves
        "dino_trex" -> Icons.AutoMirrored.Filled.DirectionsRun
        "dino_triceratops" -> Icons.Default.Shield
        "obj_lantern" -> Icons.Default.Lightbulb
        "obj_compass" -> Icons.Default.Explore
        "veh_sportscar" -> Icons.Default.DirectionsCar
        "veh_rover" -> Icons.Default.PrecisionManufacturing
        "space_earth" -> Icons.Default.Public
        "space_saturn" -> Icons.Default.AutoAwesome
        "space_rocket" -> Icons.Default.RocketLaunch
        "more_robot" -> Icons.Default.SmartToy
        "more_pyramid" -> Icons.Default.AccountBalance
        "custom_photo" -> Icons.Default.Image
        "custom_model" -> Icons.Default.ViewInAr
        "food_fruit", "food_carrot", "food_berry" -> Icons.Default.Restaurant
        "food_fish" -> Icons.Default.SetMeal
        "food_grain" -> Icons.Default.Grass
        "food_flora" -> Icons.Default.LocalFlorist
        "food_energy" -> Icons.Default.Bolt
        "drink_water" -> Icons.Default.WaterDrop
        "drink_juice" -> Icons.Default.LocalDrink
        "item_lantern" -> Icons.Default.Lightbulb
        "item_compass" -> Icons.Default.Explore
        "item_plant" -> Icons.Default.Eco
        else -> Icons.Default.Toys
    }

    fun iconForCategory(category: CategoryId): ImageVector = when (category) {
        CategoryId.ANIMALS -> Icons.Default.Pets
        CategoryId.DINOSAURS -> Icons.Default.Terrain
        CategoryId.OBJECTS -> Icons.Default.Architecture
        CategoryId.VEHICLES -> Icons.Default.DirectionsCar
        CategoryId.SPACE -> Icons.Default.RocketLaunch
        CategoryId.MORE -> Icons.Default.SmartToy
    }
}
