package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalizedStrings
import com.example.model.CategoryId
import com.example.ui.components.NeonTopBanner
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.TextPrimary

private data class CategoryTileSpec(
    val id: CategoryId,
    val badge: String,
    val emoji: String,
    val accent: Color,
    @DrawableRes val imageRes: Int
)

@Composable
fun HomeHubScreen(
    strings: LocalizedStrings,
    onOpenCategory: (CategoryId) -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = listOf(
        CategoryTileSpec(CategoryId.ANIMALS, "3D", "🐼", CyanNeon, R.drawable.img_cat_animals_dino),
        CategoryTileSpec(CategoryId.DINOSAURS, "4D", "🦖", EmeraldNeon, R.drawable.img_cat_animals_dino),
        CategoryTileSpec(CategoryId.OBJECTS, "3D+", "🏮", GoldAccent, R.drawable.img_cat_objects_more),
        CategoryTileSpec(CategoryId.VEHICLES, "AR", "🏎️", ElectricBlue, R.drawable.img_cat_space_vehicles),
        CategoryTileSpec(CategoryId.SPACE, "VR", "🪐", PurpleNeon, R.drawable.img_cat_space_vehicles),
        CategoryTileSpec(CategoryId.MORE, "2D→3D", "🤖", RoyalIndigo, R.drawable.img_cat_objects_more)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        NeonTopBanner(
            title = strings.appName,
            subtitle = strings.slogan,
            showHomeButton = false,
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenImport,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepSpaceBg.copy(alpha = 0.45f))
                            .testTag("home_import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = strings.import2d3d,
                            tint = GoldAccent
                        )
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Fixed non-scrolling responsive grid filling exact available viewport space
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWide = maxWidth > maxHeight
            val cols = if (isWide) 3 else 2
            val rows = if (isWide) 2 else 3
            val spacing = 10.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing)
                    ) {
                        for (c in 0 until cols) {
                            val tile = tiles[r * cols + c]
                            CategoryCard(
                                title = strings.categoryTitle(tile.id),
                                spec = tile,
                                onClick = { onOpenCategory(tile.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("category_card_${tile.id.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    spec: CategoryTileSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardSurface)
            .border(1.4.dp, spec.accent.copy(alpha = 0.68f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = spec.imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.68f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CardSurfaceElevated.copy(alpha = 0.25f),
                            DeepSpaceBg.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = spec.accent.copy(alpha = 0.24f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, spec.accent)
            ) {
                Text(
                    text = spec.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(text = spec.emoji, style = MaterialTheme.typography.headlineSmall)
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(spec.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = title,
                    tint = DeepSpaceBg,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
