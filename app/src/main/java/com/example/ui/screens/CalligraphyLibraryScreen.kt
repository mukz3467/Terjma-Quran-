package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteStyleEntity
import com.example.data.local.SavedColorPaletteEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.BackgroundAsset
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.CalligraphyCategory
import com.example.data.model.CalligraphyStylePreset
import com.example.data.model.HeadingOrnamentType
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.ArabicCalligraphyHeadingView
import com.example.ui.components.BackgroundVisualRenderer
import com.example.ui.components.CalligraphyColorsTabContent

/**
 * Arabic Calligraphy Heading Style Library:
 * Transparently presents 14 real OFL-licensed Arabic/Urdu font families × 16 color/gradient palettes
 * × 10 ornament/frame treatments = 2,240 genuinely distinct lazy-loaded heading design presets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalligraphyLibraryScreen(
    surahNumber: Int,
    currentStyle: SurahHeadingStyleEntity,
    previewBackground: BackgroundAsset,
    favoritesAndRecents: List<FavoriteStyleEntity>,
    savedPalettes: List<SavedColorPaletteEntity>,
    onBack: () -> Unit,
    onApplyPreset: (Int, CalligraphyStylePreset) -> Unit,
    onUpdateStyle: (SurahHeadingStyleEntity) -> Unit,
    onApplyToAllSurahs: (SurahHeadingStyleEntity) -> Unit,
    onResetSurahStyle: (Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSavePalette: (String, SurahHeadingStyleEntity) -> Unit,
    onDeletePalette: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val surah = QuranSurahCatalog.byNumber(surahNumber)
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var visibleCount by remember(searchQuery, selectedCategory) { mutableIntStateOf(40) }

    val favoriteIds = remember(favoritesAndRecents) {
        favoritesAndRecents.filter { it.isFavorite }.map { it.styleId }.toSet()
    }
    val recentIds = remember(favoritesAndRecents) {
        favoritesAndRecents.filter { it.lastUsedAtMs > 0L }.sortedByDescending { it.lastUsedAtMs }.map { it.styleId }.toSet()
    }

    val filteredPresets = remember(searchQuery, selectedCategory, favoriteIds, recentIds) {
        val q = searchQuery.trim().lowercase()
        CalligraphyCatalog.allStyles.filter { preset ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Trending" -> preset.isTrending
                "Favorites" -> favoriteIds.contains(preset.id)
                "Recent" -> recentIds.contains(preset.id)
                else -> preset.category.label == selectedCategory
            }
            val queryOk = q.isEmpty() ||
                preset.name.lowercase().contains(q) ||
                preset.fontDef.displayName.lowercase().contains(q) ||
                preset.colorPreset.name.lowercase().contains(q) ||
                preset.ornament.label.lowercase().contains(q) ||
                preset.category.label.lowercase().contains(q)
            catOk && queryOk
        }
    }

    val categoryLabels = remember {
        listOf("Trending", "All", "Favorites", "Recent") +
            CalligraphyCategory.entries
                .filter { it != CalligraphyCategory.ALL && it != CalligraphyCategory.TRENDING }
                .map { it.label }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("calligraphy_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Arabic Calligraphy Studio",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${CalligraphyCatalog.fontFamilies.size} OFL fonts • ${CalligraphyCatalog.totalStyleCount} distinct styles • Surah ${surah.number}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onResetSurahStyle(surahNumber) },
                modifier = Modifier.testTag("calligraphy_reset_btn")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Surah heading style")
            }
        }

        // Live Preview Banner over selected video background (generous height so Al-Quran Crest never clips)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
        ) {
            BackgroundVisualRenderer(asset = previewBackground, animateEffects = false, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xA607111C), Color(0x550A1422), Color(0xB8050E12))))
            )
            ArabicCalligraphyHeadingView(
                surahNumber = surahNumber,
                style = currentStyle,
                previewScale = 0.90f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .align(Alignment.Center)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Quick Apply-to-All Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onApplyToAllSurahs(currentStyle) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("apply_style_all_surahs_btn")
            ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Apply to All 114 Surahs", maxLines = 1)
            }
        }

        Spacer(Modifier.height(6.dp))

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Styles (${CalligraphyCatalog.totalStyleCount})") },
                modifier = Modifier.testTag("calligraphy_tab_browse")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Colors") },
                modifier = Modifier.testTag("calligraphy_tab_colors")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Effects") },
                modifier = Modifier.testTag("calligraphy_tab_effects")
            )
        }

        when (selectedTab) {
            0 -> {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Thuluth, Kufic, Gold, Crescent, Amiri...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("calligraphy_search_input")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categoryLabels) { label ->
                        FilterChip(
                            selected = selectedCategory == label,
                            onClick = { selectedCategory = label },
                            label = { Text(label) },
                            modifier = Modifier.testTag("cal_cat_${label.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                Text(
                    text = "Showing ${minOf(visibleCount, filteredPresets.size)} of ${filteredPresets.size} presets • ${CalligraphyCatalog.LICENSE_SUMMARY}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                val pageItems = remember(filteredPresets, visibleCount) {
                    filteredPresets.take(visibleCount)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pageItems, key = { it.id }) { preset ->
                        val previewEntity = remember(surahNumber, preset) {
                            SurahHeadingStyleEntity.fromPreset(surahNumber, preset)
                        }
                        val isActive = currentStyle.presetId == preset.id
                        val isFav = favoriteIds.contains(preset.id)

                        val cardBackdrop = remember(preset.index) {
                            when (preset.index % 5) {
                                0 -> Brush.verticalGradient(listOf(Color(0xFF1A1530), Color(0xFF3E2347), Color(0xFF182635)))
                                1 -> Brush.verticalGradient(listOf(Color(0xFF0A1B2E), Color(0xFF1B3A57), Color(0xFF091420)))
                                2 -> Brush.verticalGradient(listOf(Color(0xFF2B1820), Color(0xFF5A2A35), Color(0xFF1A1525)))
                                3 -> Brush.verticalGradient(listOf(Color(0xFF071F1B), Color(0xFF124036), Color(0xFF061513)))
                                else -> Brush.verticalGradient(listOf(Color(0xFF241B12), Color(0xFF4A311E), Color(0xFF12161E)))
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyPreset(surahNumber, preset) }
                                .testTag("cal_preset_${preset.index}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBackdrop)
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ArabicCalligraphyHeadingView(
                                        surahNumber = surahNumber,
                                        style = previewEntity,
                                        previewScale = 0.72f,
                                        showSubtitleOverride = false,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (preset.isTrending) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xE6D4AF37),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                        ) {
                                            Text(
                                                text = "TRENDING",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF111111),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${preset.category.label} • ${preset.ornament.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(preset.id) },
                                        modifier = Modifier.testTag("cal_fav_${preset.index}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isFav) "Remove favorite" else "Add favorite",
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visibleCount < filteredPresets.size) {
                        item {
                            Button(
                                onClick = { visibleCount += 60 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("cal_load_more_btn")
                            ) {
                                Text("Load More Styles (${filteredPresets.size - visibleCount} remaining)")
                            }
                        }
                    } else if (filteredPresets.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                            ) {
                                Text(
                                    text = "No calligraphy presets match this filter. Try clearing the search box or tapping a heart to save favorites.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 120.dp)
                ) {
                    CalligraphyColorsTabContent(
                        style = currentStyle,
                        savedPalettes = savedPalettes,
                        onStyleChange = onUpdateStyle,
                        onSavePalette = onSavePalette,
                        onDeletePalette = onDeletePalette
                    )
                }
            }

            2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .padding(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Ornament, Frame & Depth Preset", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeadingOrnamentType.entries.forEach { orn ->
                            FilterChip(
                                selected = currentStyle.ornamentType == orn.id,
                                onClick = { onUpdateStyle(currentStyle.copy(ornamentType = orn.id)) },
                                label = { Text(orn.label) },
                                modifier = Modifier.testTag("ornament_${orn.id}")
                            )
                        }
                    }

                    Text("Font Size: ${currentStyle.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = currentStyle.fontSizeSp,
                        onValueChange = { onUpdateStyle(currentStyle.copy(fontSizeSp = it)) },
                        valueRange = 22f..60f
                    )

                    Text("Vertical Position: ${(currentStyle.positionFractionY * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = currentStyle.positionFractionY,
                        onValueChange = { onUpdateStyle(currentStyle.copy(positionFractionY = it)) },
                        valueRange = 0.10f..0.44f
                    )

                    Text("Outline Stroke Width: ${"%.1f".format(currentStyle.outlineWidth)}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = currentStyle.outlineWidth,
                        onValueChange = { onUpdateStyle(currentStyle.copy(outlineWidth = it)) },
                        valueRange = 0f..6f
                    )

                    Text("3D Emboss Depth: ${"%.1f".format(currentStyle.embossDepth)}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = currentStyle.embossDepth,
                        onValueChange = { onUpdateStyle(currentStyle.copy(embossDepth = it)) },
                        valueRange = 0f..5f
                    )

                    Text("Shadow / Glow Softness: ${currentStyle.shadowRadius.toInt()}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = currentStyle.shadowRadius,
                        onValueChange = { onUpdateStyle(currentStyle.copy(shadowRadius = it)) },
                        valueRange = 0f..28f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Authentic Arabic Diacritics (Tashkeel)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentStyle.showDiacritics,
                            onCheckedChange = { onUpdateStyle(currentStyle.copy(showDiacritics = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Surah Subtitle & Narrator Credit", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentStyle.showSubtitle,
                            onCheckedChange = { onUpdateStyle(currentStyle.copy(showSubtitle = it)) }
                        )
                    }
                }
            }
        }
    }
}
