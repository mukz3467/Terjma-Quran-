package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.captions.SubtitleParser
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.ArabicCalligraphyHeadingView

/**
 * Dedicated Surah Selection screen displaying all 114 Surahs with each Surah's
 * independent styled Arabic calligraphy heading rendered live.
 */
@Composable
fun SurahSelectionScreen(
    headingStyles: List<SurahHeadingStyleEntity>,
    onBack: () -> Unit,
    onPlaySurah: (Int) -> Unit,
    onDesignHeading: (Int) -> Unit,
    onEditCaptions: (Int) -> Unit,
    onOpenEditor: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val stylesBySurah = remember(headingStyles) { headingStyles.associateBy { it.surahNumber } }

    val filteredSurahs = remember(query, filter, stylesBySurah) {
        val q = query.trim().lowercase()
        QuranSurahCatalog.allSurahs.filter { s ->
            val matchFilter = when (filter) {
                "Makki" -> s.revelationType.equals("Makki", ignoreCase = true)
                "Madani" -> s.revelationType.equals("Madani", ignoreCase = true)
                "Customized" -> stylesBySurah.containsKey(s.number)
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                s.number.toString() == q ||
                s.englishName.lowercase().contains(q) ||
                s.englishMeaning.lowercase().contains(q) ||
                s.urduName.contains(query.trim()) ||
                s.arabicTitle.contains(query.trim())
            matchFilter && matchQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("surah_select_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Surah Selection (114)",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stylesBySurah.size} custom Arabic headings saved • Tap to design independently",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search Surah by number, English, Urdu, or Arabic") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("surah_selection_search")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Makki", "Madani", "Customized").forEach { label ->
                FilterChip(
                    selected = filter == label,
                    onClick = { filter = label },
                    label = { Text(label) },
                    modifier = Modifier.testTag("surah_filter_${label.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredSurahs, key = { it.number }) { surah ->
                val style = stylesBySurah[surah.number] ?: SurahHeadingStyleEntity.defaultFor(surah.number)
                val fontName = CalligraphyCatalog.fontById(style.fontFamilyId).displayName
                val durationMs = ArchiveUrduAudioCatalog.durationMsFor(surah.number)
                val isCustomized = stylesBySurah.containsKey(surah.number)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_selection_card_${surah.number}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Live Arabic calligraphy banner preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF071915),
                                            Color(0xFF0E2D26),
                                            Color(0xFF051310)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isCustomized) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(vertical = 6.dp)
                        ) {
                            ArabicCalligraphyHeadingView(
                                surahNumber = surah.number,
                                style = style,
                                previewScale = 0.72f,
                                showSubtitleOverride = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "#${surah.number}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surah.englishName} (${surah.englishMeaning})",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${surah.revelationType} • ${surah.ayahCount} ayahs • ${SubtitleParser.formatDurationSimple(durationMs)} • $fontName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCustomized) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Custom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onDesignHeading(surah.number) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("design_heading_btn_${surah.number}")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Style", maxLines = 1)
                            }
                            IconButton(
                                onClick = { onPlaySurah(surah.number) },
                                modifier = Modifier.testTag("surah_sel_play_${surah.number}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Surah ${surah.englishName}")
                            }
                            IconButton(
                                onClick = { onEditCaptions(surah.number) },
                                modifier = Modifier.testTag("surah_sel_captions_${surah.number}")
                            ) {
                                Icon(Icons.Rounded.ClosedCaption, contentDescription = "Edit Urdu captions")
                            }
                            IconButton(
                                onClick = { onOpenEditor(surah.number) },
                                modifier = Modifier.testTag("surah_sel_studio_${surah.number}")
                            ) {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = "Open in Video Studio")
                            }
                        }
                    }
                }
            }
        }
    }
}
