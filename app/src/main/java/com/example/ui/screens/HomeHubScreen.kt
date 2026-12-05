package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import com.example.model.AppLanguage
import com.example.model.CatalogEntity
import com.example.model.CategoryId
import com.example.model.ViewMode
import com.example.ui.components.EntityIconMapper
import com.example.ui.components.PhotoAssetThumb
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TopBarHorizontalGradient

private data class CategoryTileSpec(
    val id: CategoryId,
    val badge: String,
    val accent: Color,
    @DrawableRes val imageRes: Int
)

@Composable
fun HomeHubScreen(
    activeEntity: CatalogEntity,
    activeMode: ViewMode,
    language: AppLanguage,
    strings: LocalizedStrings,
    onOpenCategory: (CategoryId) -> Unit,
    onOpenActiveViewport: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = listOf(
        CategoryTileSpec(CategoryId.ANIMALS, "3D", CyanNeon, R.drawable.photo_cat_animals),
        CategoryTileSpec(CategoryId.DINOSAURS, "4D", EmeraldNeon, R.drawable.photo_cat_dinosaurs),
        CategoryTileSpec(CategoryId.OBJECTS, "3D+", GoldAccent, R.drawable.photo_cat_objects),
        CategoryTileSpec(CategoryId.VEHICLES, "AR", ElectricBlue, R.drawable.photo_cat_vehicles),
        CategoryTileSpec(CategoryId.SPACE, "VR", PurpleNeon, R.drawable.photo_cat_space),
        CategoryTileSpec(CategoryId.MORE, "2D→3D", RoyalIndigo, R.drawable.photo_cat_more)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Strict 3-element Top Bar: Brand Header | Active Mode/Entity Pill | Settings Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TopBarHorizontalGradient)
                .border(1.2.dp, CyanNeon.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Element 1: Brand Title & Slogan
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.slogan,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Element 2: Active Mode & Entity Indicator Pill (1-tap resume scene)
            Surface(
                color = DeepSpaceBg.copy(alpha = 0.58f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f)),
                modifier = Modifier
                    .clickable(onClick = onOpenActiveViewport)
                    .testTag("home_active_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    PhotoAssetThumb(
                        photoAssetPath = activeEntity.photoAssetPath,
                        fallbackIconKey = activeEntity.iconKey,
                        contentDescription = activeEntity.localizedName(language),
                        size = 24.dp,
                        borderColor = CyanNeon
                    )
                    Text(
                        text = activeMode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Element 3: Unified Settings Button
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DeepSpaceBg.copy(alpha = 0.45f))
                    .testTag("home_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = strings.settings,
                    tint = GoldAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Fixed Non-Scrolling Responsive Category Grid (2x3 Portrait / 3x2 Landscape)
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
            .border(1.4.dp, spec.accent.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = spec.imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.88f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            DeepSpaceBg.copy(alpha = 0.35f),
                            DeepSpaceBg.copy(alpha = 0.90f)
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
                color = DeepSpaceBg.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, spec.accent)
            ) {
                Text(
                    text = spec.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(DeepSpaceBg.copy(alpha = 0.78f))
                    .border(1.dp, spec.accent.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EntityIconMapper.iconForCategory(spec.id),
                    contentDescription = title,
                    tint = spec.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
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
