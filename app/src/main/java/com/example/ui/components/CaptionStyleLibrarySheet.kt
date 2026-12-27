package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.CaptionStyleEntity
import com.example.data.model.CaptionBoxStyle
import com.example.data.model.CaptionFontGroup
import com.example.data.model.UrduCaptionStyleCatalog
import com.example.data.model.UrduCaptionStylePreset

/**
 * Searchable, lazy-loaded modal picker showcasing all 1,280 Urdu Auto-Caption style presets
 * (10 OFL Urdu/Arabic font families × 16 color palettes × 8 frame/box/effect treatments).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptionStyleLibrarySheet(
    surahNumber: Int,
    sampleText: String,
    currentStyle: CaptionStyleEntity,
    onDismiss: () -> Unit,
    onApplyPreset: (UrduCaptionStylePreset) -> Unit,
    onUpdateStyle: (CaptionStyleEntity) -> Unit = {},
    onApplyToAllSurahs: (CaptionStyleEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Trending") }
    var visibleCount by remember(searchQuery, selectedFilter) { mutableIntStateOf(40) }

    val previewText = remember(sampleText) {
        sampleText.ifBlank { UrduCaptionStyleCatalog.SAMPLE_URDU_LINE }
    }

    val filterLabels = remember {
        listOf("Trending", "All") +
            CaptionFontGroup.entries.map { it.label } +
            CaptionBoxStyle.entries.map { it.shortTag }
    }

    val filteredPresets = remember(searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        UrduCaptionStyleCatalog.allPresets.filter { preset ->
            val matchFilter = when (selectedFilter) {
                "All" -> true
                "Trending" -> preset.isTrending
                else -> preset.fontGroup.label == selectedFilter || preset.boxStyle.shortTag == selectedFilter
            }
            val matchQuery = q.isEmpty() ||
                preset.name.lowercase().contains(q) ||
                preset.fontChoice.displayName.lowercase().contains(q) ||
                preset.fontGroup.label.lowercase().contains(q) ||
                preset.palette.name.lowercase().contains(q) ||
                preset.boxStyle.label.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Urdu Caption Styles (${UrduCaptionStyleCatalog.totalCount})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "12 OFL fonts × 16 palettes × 10 floating/frame effects",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("caption_style_sheet_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close style library")
                }
            }

            // Live current style banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF10151F), Color(0xFF1B2332), Color(0xFF0B0E15)))
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                StyledUrduCaptionBox(
                    text = previewText,
                    style = currentStyle,
                    fontSizeScale = 0.72f,
                    maxLines = 2
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Styles (${UrduCaptionStyleCatalog.totalCount})") },
                    modifier = Modifier.testTag("cap_sheet_tab_styles")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Colors") },
                    modifier = Modifier.testTag("cap_sheet_tab_colors")
                )
            }

            if (selectedTab == 1) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    CaptionColorCustomizerContent(
                        style = currentStyle,
                        onStyleChange = onUpdateStyle,
                        onApplyColorsToAllSurahs = onApplyToAllSurahs
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onApplyToAllSurahs(currentStyle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_caption_style_all_btn")
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Current Style to All 114 Surahs")
                    }
                }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Nastaliq, Amiri, Gold, Glow, Parchment...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("caption_style_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterLabels) { label ->
                    FilterChip(
                        selected = selectedFilter == label,
                        onClick = { selectedFilter = label },
                        label = { Text(label) },
                        modifier = Modifier.testTag("cap_style_filter_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Text(
                text = "Showing ${minOf(visibleCount, filteredPresets.size)} of ${filteredPresets.size} presets • ${UrduCaptionStyleCatalog.LICENSE_SUMMARY}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            val pageItems = remember(filteredPresets, visibleCount) {
                filteredPresets.take(visibleCount)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pageItems, key = { it.id }) { preset ->
                    val entity = remember(surahNumber, preset) {
                        CaptionStyleEntity.fromPreset(surahNumber, preset)
                    }
                    val isSelected = currentStyle.presetId == preset.id

                    val capBackdrop = remember(preset.index) {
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
                            .clickable { onApplyPreset(preset) }
                            .testTag("caption_preset_${preset.index}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(capBackdrop)
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                StyledUrduCaptionBox(
                                    text = previewText,
                                    style = entity,
                                    fontSizeScale = 0.70f,
                                    maxLines = 2
                                )
                                if (preset.isTrending) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xE6D4AF37),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.fontGroup.label} • ${preset.boxStyle.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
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
                                    .testTag("caption_style_load_more_btn")
                            ) {
                                Text("Load More Caption Styles (${filteredPresets.size - visibleCount} remaining)")
                            }
                        }
                    }
                }
            }
        }
    }
}
