package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.assets.AssetInspection
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CatalogEntity
import com.example.model.CategoryId
import com.example.model.GalleryMediaItem
import com.example.model.OrientationPref
import com.example.model.RenderQuality
import com.example.projects.SceneProject
import com.example.ui.components.NeonTopBanner
import com.example.ui.components.PhotoAssetThumb
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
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
    onSetIpdMeters: (Float) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onResetDefaults: () -> Unit
) {
    BackHandler { onBackHome() }
    var showHelpDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Strict 3-element Top Bar: Home | Settings Title | Help Button
        NeonTopBanner(
            title = strings.settingsTitle,
            showHomeButton = true,
            onHomeClick = onBackHome,
            trailingContent = {
                IconButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("settings_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = strings.help,
                        tint = CyanNeon
                    )
                }
            }
        )

        // Adaptive non-scrolling layout on standard screens; 2-column in landscape
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth > maxHeight
            val compactVert = maxHeight < 520.dp

            val displayCard: @Composable () -> Unit = {
                SettingSectionCard(title = strings.settingsDisplayGroup) {
                    Text(strings.orientationLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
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

                    Text(strings.qualityLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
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

                    Text(strings.themeLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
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

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${strings.ipdLabel}: ${(settings.ipdMeters * 1000).toInt()}mm",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanNeon,
                            modifier = Modifier.width(128.dp)
                        )
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 22.dp) {
                            Slider(
                                value = settings.ipdMeters,
                                onValueChange = onSetIpdMeters,
                                valueRange = 0.052f..0.076f,
                                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = PurpleNeon),
                                modifier = Modifier.weight(1f).height(28.dp)
                            )
                        }
                    }
                }
            }

            val audioAndSystemCard: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSectionCard(title = strings.settingsAudioGroup) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.soundAudioLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Switch(
                                checked = settings.soundEnabled,
                                onCheckedChange = onSetSound,
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepSpaceBg, checkedTrackColor = CyanNeon)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.vibrationLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Switch(
                                checked = settings.vibrationEnabled,
                                onCheckedChange = onSetVibration,
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepSpaceBg, checkedTrackColor = EmeraldNeon)
                            )
                        }
                    }

                    SettingSectionCard(title = strings.settingsSystemGroup) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            AppLanguage.entries.forEach { lang ->
                                SelectablePill(
                                    label = lang.displayName,
                                    selected = settings.language == lang,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSetLanguage(lang) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showHelpDialog = true },
                                border = BorderStroke(1.dp, CyanNeon),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.help, style = MaterialTheme.typography.labelSmall, color = CyanNeon)
                            }
                            OutlinedButton(
                                onClick = onOpenDiagnostics,
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.MonitorHeart, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.diagnostics, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            }
                        }

                        OutlinedButton(
                            onClick = onResetDefaults,
                            border = BorderStroke(1.dp, CoralDanger),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_default_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.resetDefaults, color = CoralDanger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (compactVert) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) { displayCard() }
                    Box(modifier = Modifier.weight(1f)) { audioAndSystemCard() }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (compactVert) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayCard()
                    audioAndSystemCard()
                }
            }
        }
    }

    if (showHelpDialog) {
        Dialog(onDismissRequest = { showHelpDialog = false }) {
            Surface(
                color = CardSurfaceElevated,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, CyanNeon),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.helpTitle, style = MaterialTheme.typography.titleMedium, color = CyanNeon, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showHelpDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = strings.closeLabel, tint = TextPrimary)
                        }
                    }
                    HelpCard(strings.helpGestureTitle, strings.helpGestureBody, CyanNeon)
                    HelpCard(strings.helpModesTitle, strings.helpModesBody, GoldAccent)
                    HelpCard(strings.helpImportTitle, strings.helpImportBody, EmeraldNeon)
                    Button(
                        onClick = { showHelpDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanNeon),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.closeLabel, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
                    }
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
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CyanNeon, fontWeight = FontWeight.Bold)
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
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) CyanNeon else Color.Gray.copy(alpha = 0.25f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedLibraryScreen(
    initialSubTab: Int,
    entities: List<CatalogEntity>,
    galleryItems: List<GalleryMediaItem>,
    favoriteIds: Set<String>,
    projects: List<SceneProject>,
    lastInspection: AssetInspection?,
    language: AppLanguage,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEntity: (CatalogEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSaveCurrentProject: (String) -> Unit,
    onLoadProject: (SceneProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenPhotoStudio: () -> Unit,
    onOpenGames: () -> Unit
) {
    BackHandler { onBackHome() }
    val context = LocalContext.current
    var activeTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var selectedCategory by remember { mutableStateOf<CategoryId?>(null) }
    var projectNameInput by remember { mutableStateOf("") }

    val filteredEntities = remember(entities, selectedCategory) {
        if (selectedCategory == null) entities else entities.filter { it.category == selectedCategory }
    }
    val favEntities = remember(entities, favoriteIds) {
        entities.filter { favoriteIds.contains(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 3-element Top Bar: Home | Library Title | Unified Settings
        NeonTopBanner(
            title = strings.libraryTab,
            subtitle = "${entities.size} ${strings.allEntitiesLabel} • ${galleryItems.size} ${strings.galleryTab}",
            showHomeButton = true,
            onHomeClick = onBackHome,
            trailingContent = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("library_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = GoldAccent)
                }
            }
        )

        // 3 Unified Tabs: Categories | Gallery | Favorites
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LibraryTabButton(
                label = strings.categoriesTab,
                selected = activeTab == 0,
                accent = CyanNeon,
                modifier = Modifier.weight(1f).testTag("lib_tab_categories")
            ) { activeTab = 0 }
            LibraryTabButton(
                label = "${strings.galleryTab} (${galleryItems.size})",
                selected = activeTab == 1,
                accent = EmeraldNeon,
                modifier = Modifier.weight(1f).testTag("lib_tab_gallery")
            ) { activeTab = 1 }
            LibraryTabButton(
                label = "${strings.favoritesTab} (${favEntities.size})",
                selected = activeTab == 2,
                accent = GoldAccent,
                modifier = Modifier.weight(1f).testTag("lib_tab_favorites")
            ) { activeTab = 2 }
        }

        when (activeTab) {
            0 -> {
                // Quick shortcuts for Photo Studio & 4D Quiz + Category Filter Chips (non-scrolling wrap!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenPhotoStudio,
                        border = BorderStroke(1.dp, CyanNeon),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.photoStudio, style = MaterialTheme.typography.labelMedium, color = CyanNeon)
                    }
                    OutlinedButton(
                        onClick = onOpenGames,
                        border = BorderStroke(1.dp, PurpleNeon),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = PurpleNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.games, style = MaterialTheme.typography.labelMedium, color = PurpleNeon)
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryFilterPill(strings.allEntitiesLabel, selectedCategory == null) {
                        selectedCategory = null
                    }
                    CategoryId.entries.forEach { cat ->
                        CategoryFilterPill(strings.categoryTitle(cat), selectedCategory == cat) {
                            selectedCategory = cat
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredEntities, key = { it.id }) { ent ->
                        val isFav = favoriteIds.contains(ent.id)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.42f)),
                            modifier = Modifier.clickable { onOpenEntity(ent) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    PhotoAssetThumb(
                                        photoAssetPath = ent.photoAssetPath,
                                        fallbackIconKey = ent.iconKey,
                                        contentDescription = ent.localizedName(language),
                                        size = 54.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        borderColor = CyanNeon
                                    )
                                    IconButton(
                                        onClick = { onToggleFavorite(ent.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = strings.favorites,
                                            tint = if (isFav) CoralDanger else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ent.localizedName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.massLabel}: ${ent.mass}kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanNeon
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (galleryItems.isEmpty()) {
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
                        items(galleryItems, key = { it.id }) { media ->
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
                                            modifier = Modifier.align(Alignment.Center).size(44.dp)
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

            else -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = projectNameInput,
                        onValueChange = { projectNameInput = it },
                        placeholder = { Text(strings.saveCurrentProject) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSaveCurrentProject(projectNameInput)
                            projectNameInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                        modifier = Modifier.testTag("save_project_btn")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = strings.saveCurrentProject, tint = DeepSpaceBg)
                    }
                }

                if (lastInspection != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (lastInspection.valid) EmeraldNeon else CoralDanger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${lastInspection.kind.uppercase()}: ${lastInspection.summary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lastInspection.valid) EmeraldNeon else CoralDanger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (favEntities.isEmpty() && projects.isEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(favEntities, key = { "fav_${it.id}" }) { entity ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenEntity(entity) }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PhotoAssetThumb(
                                        photoAssetPath = entity.photoAssetPath,
                                        fallbackIconKey = entity.iconKey,
                                        contentDescription = entity.localizedName(language),
                                        size = 48.dp,
                                        shape = RoundedCornerShape(10.dp),
                                        borderColor = CyanNeon
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entity.localizedName(language), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                        Text(entity.localizedFact(language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onToggleFavorite(entity.id) }) {
                                        Icon(Icons.Default.Favorite, contentDescription = strings.favorites, tint = CoralDanger)
                                    }
                                }
                            }
                        }

                        items(projects, key = { "proj_${it.id}" }) { proj ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().clickable { onLoadProject(proj) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${proj.entityId} • ${proj.viewMode.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanNeon
                                        )
                                    }
                                    IconButton(onClick = { onDeleteProject(proj.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CoralDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent else CardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) DeepSpaceBg else TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) ElectricBlue else CardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) CyanNeon else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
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
private fun HelpCard(title: String, body: String, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
