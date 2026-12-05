package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CatalogEntity
import com.example.model.GalleryMediaItem
import com.example.model.OrientationPref
import com.example.model.RenderQuality
import com.example.ui.components.EntityIconMapper
import com.example.ui.components.NeonTopBanner
import com.example.ui.components.PhotoAssetThumb
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon

@Composable
fun SettingsScreen(
    settings: AppSettings,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onSetOrientation: (OrientationPref) -> Unit,
    onSetTheme: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetQuality: (RenderQuality) -> Unit,
    onResetDefaults: () -> Unit
) {
    BackHandler { onBackHome() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        NeonTopBanner(
            title = strings.settingsTitle,
            showHomeButton = true,
            onHomeClick = onBackHome
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item {
                SettingSectionCard(title = strings.themeLabel) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SelectablePill(
                            label = strings.darkMode,
                            selected = settings.darkTheme,
                            modifier = Modifier.weight(1f).testTag("theme_dark_pill"),
                            onClick = { onSetTheme(true) }
                        )
                        SelectablePill(
                            label = strings.lightMode,
                            selected = !settings.darkTheme,
                            modifier = Modifier.weight(1f).testTag("theme_light_pill"),
                            onClick = { onSetTheme(false) }
                        )
                    }
                }
            }

            item {
                SettingSectionCard(title = strings.orientationLabel) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            OrientationPref.AUTO to strings.auto,
                            OrientationPref.LANDSCAPE to strings.landscape,
                            OrientationPref.PORTRAIT to strings.portrait
                        ).forEach { (pref, label) ->
                            SelectablePill(
                                label = label,
                                selected = settings.orientation == pref,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetOrientation(pref) }
                            )
                        }
                    }
                }
            }

            item {
                SettingSectionCard(title = strings.languageLabel) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEach { lang ->
                            SelectablePill(
                                label = lang.displayName,
                                selected = settings.language == lang,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetLanguage(lang) }
                            )
                        }
                    }
                }
            }

            item {
                SettingSectionCard(title = strings.qualityLabel) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            RenderQuality.LOW to strings.qualityLow,
                            RenderQuality.MEDIUM to strings.qualityMedium,
                            RenderQuality.HIGH to strings.qualityHigh
                        ).forEach { (q, label) ->
                            SelectablePill(
                                label = label,
                                selected = settings.quality == q,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetQuality(q) }
                            )
                        }
                    }
                }
            }

            item {
                SettingSectionCard(title = strings.soundAudioLabel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.soundAudioLabel, color = MaterialTheme.colorScheme.onSurface)
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = onSetSound,
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepSpaceBg, checkedTrackColor = CyanNeon)
                        )
                    }
                }
            }

            item {
                SettingSectionCard(title = strings.vibrationLabel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.vibrationLabel, color = MaterialTheme.colorScheme.onSurface)
                        Switch(
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onSetVibration,
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepSpaceBg, checkedTrackColor = EmeraldNeon)
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onResetDefaults,
                    border = BorderStroke(1.dp, CoralDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_default_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = CoralDanger)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.resetDefaults, color = CoralDanger, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            content()
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) CyanNeon else Color.Gray.copy(alpha = 0.25f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        )
    }
}

@Composable
fun GalleryScreen(
    items: List<GalleryMediaItem>,
    strings: LocalizedStrings,
    onBackHome: () -> Unit
) {
    BackHandler { onBackHome() }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        NeonTopBanner(title = strings.gallery, showHomeButton = true, onHomeClick = onBackHome)
        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Collections, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.emptyGallery, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { media ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(150.dp)
                            .clickable {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(
                                            Uri.parse(media.uriString),
                                            if (media.isVideo) "video/*" else "image/*"
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = Uri.parse(media.uriString),
                                contentDescription = media.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (media.isVideo) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(44.dp)
                                )
                            }
                            Text(
                                text = media.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(DeepSpaceBg.copy(alpha = 0.72f))
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    entities: List<CatalogEntity>,
    favoriteIds: Set<String>,
    language: AppLanguage,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onOpenEntity: (CatalogEntity) -> Unit
) {
    BackHandler { onBackHome() }
    val favEntities = remember(entities, favoriteIds) { entities.filter { favoriteIds.contains(it.id) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        NeonTopBanner(title = strings.favorites, showHomeButton = true, onHomeClick = onBackHome)
        Spacer(modifier = Modifier.height(12.dp))

        if (favEntities.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.emptyFavorites, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favEntities, key = { it.id }) { entity ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEntity(entity) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PhotoAssetThumb(
                                photoAssetPath = entity.photoAssetPath,
                                fallbackIconKey = entity.iconKey,
                                contentDescription = entity.localizedName(language),
                                size = 54.dp,
                                shape = RoundedCornerShape(12.dp),
                                borderColor = CyanNeon
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entity.localizedName(language), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(entity.localizedFact(language), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GamesScreen(
    entities: List<CatalogEntity>,
    language: AppLanguage,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onLaunchIn3D: (CatalogEntity) -> Unit
) {
    BackHandler { onBackHome() }
    var qIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }

    val target = entities[qIndex % entities.size]
    val options = remember(qIndex, entities) {
        val distractors = entities.filter { it.id != target.id }.shuffled().take(3)
        (distractors + target).shuffled()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        NeonTopBanner(
            title = strings.gamesTitle,
            subtitle = "${strings.gamesScore}: $score",
            showHomeButton = true,
            onHomeClick = onBackHome
        )
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.2.dp, PurpleNeon.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = GoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.gamesSubtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
                Text(
                    text = target.localizedFact(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            options.forEach { opt ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = feedback == null) {
                            val ok = opt.id == target.id
                            feedback = ok
                            if (ok) score += 10
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhotoAssetThumb(
                            photoAssetPath = opt.photoAssetPath,
                            fallbackIconKey = opt.iconKey,
                            contentDescription = opt.localizedName(language),
                            size = 42.dp,
                            shape = RoundedCornerShape(10.dp),
                            borderColor = CyanNeon
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(opt.localizedName(language), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            if (feedback != null) {
                Text(
                    text = if (feedback == true) strings.correctAnswer else strings.wrongAnswer,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (feedback == true) EmeraldNeon else CoralDanger,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onLaunchIn3D(target) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${target.localizedName(language)} - ${strings.mode3d}")
                    }
                    Button(
                        onClick = {
                            feedback = null
                            qIndex++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.nextQuestion, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HelpScreen(
    strings: LocalizedStrings,
    onBackHome: () -> Unit
) {
    BackHandler { onBackHome() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        NeonTopBanner(title = strings.helpTitle, showHomeButton = true, onHomeClick = onBackHome)
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { HelpCard(strings.helpGestureTitle, strings.helpGestureBody, CyanNeon) }
            item { HelpCard(strings.helpModesTitle, strings.helpModesBody, GoldAccent) }
            item { HelpCard(strings.helpImportTitle, strings.helpImportBody, EmeraldNeon) }
        }
    }
}

@Composable
private fun HelpCard(title: String, body: String, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
