package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.captions.SubtitleParser
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.data.model.BackgroundAsset
import com.example.data.model.BackgroundType
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.LicensedBackgroundCatalog
import com.example.data.model.QuranSurahCatalog
import com.example.ui.EditorDraftState
import com.example.ui.ExportUiState
import com.example.ui.components.VerticalVideoPreviewCanvas
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioTeal
import com.example.video.TarjumaVideoExporter
import java.io.File

private val TrackVisualColor = Color(0xFF5B7CFA)

@Composable
fun VideoEditorScreen(
    draft: EditorDraftState,
    playbackState: AudioPlaybackState,
    captions: List<CaptionSegmentEntity>,
    captionStyle: CaptionStyleEntity,
    headingStyle: SurahHeadingStyleEntity = SurahHeadingStyleEntity.defaultFor(draft.surahNumber),
    audioDurationMs: Long = ArchiveUrduAudioCatalog.durationMsFor(draft.surahNumber),
    exportState: ExportUiState,
    exportPresetLabel: String,
    onUpdateDraft: ((EditorDraftState) -> EditorDraftState) -> Unit,
    onSelectBackground: (BackgroundAsset) -> Unit,
    onOpenBackgrounds: () -> Unit,
    onOpenCalligraphy: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenCaptions: () -> Unit,
    onUpdateHeadingStyle: (SurahHeadingStyleEntity) -> Unit = {},
    onUpdateCaptionStyle: (CaptionStyleEntity) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSaveProject: () -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissExportDialog: () -> Unit,
    onSaveToGallery: (ExportedVideoEntity) -> Unit
) {
    val context = LocalContext.current
    val surah = QuranSurahCatalog.byNumber(draft.surahNumber)
    val activeCaption = remember(
        captions,
        playbackState.currentPositionMs,
        playbackState.durationMs,
        playbackState.currentSurahNumber,
        playbackState.isPlaying,
        captionStyle.syncOffsetMs
    ) {
        if (playbackState.currentSurahNumber == draft.surahNumber) {
            SubtitleParser.findActiveCaption(
                captions = captions,
                positionMs = playbackState.currentPositionMs,
                actualDurationMs = playbackState.durationMs,
                syncOffsetMs = captionStyle.syncOffsetMs,
                showFallbackBeforeStart = !playbackState.isPlaying
            )
        } else {
            captions.firstOrNull()
        }
    }

    // Export Progress / Result Modal
    if (exportState.isExporting || exportState.lastExportedFile != null || exportState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = {
                if (!exportState.isExporting) onDismissExportDialog()
            },
            title = {
                Text(
                    when {
                        exportState.isExporting -> "Rendering 9:16 MP4"
                        exportState.errorMessage != null -> "Export Issue"
                        else -> "Video Ready"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        exportState.isExporting -> {
                            Text(exportState.statusText, style = MaterialTheme.typography.bodyMedium)
                            LinearProgressIndicator(
                                progress = { exportState.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "${exportState.progressPercent}% • Keep app open until complete",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        exportState.errorMessage != null -> {
                            Text(exportState.errorMessage, color = MaterialTheme.colorScheme.error)
                        }
                        exportState.lastExportedFile != null -> {
                            val v = exportState.lastExportedFile
                            Text(
                                "Rendered ${v.resolutionLabel} MP4 (${v.fileSizeBytes / 1024} KB) with your Urdu Quran audio and synchronized Nastaliq captions.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSaveToGallery(v) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save")
                                }
                                Button(
                                    onClick = {
                                        val f = File(v.filePath)
                                        if (f.exists()) TarjumaVideoExporter.shareVideo(context, f, v.title)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (exportState.isExporting) {
                    TextButton(onClick = onCancelExport) { Text("Cancel") }
                } else {
                    TextButton(onClick = onDismissExportDialog) { Text("Done") }
                }
            }
        )
    }

    val safeMaxAudioMs = audioDurationMs.coerceAtLeast(10_000L).toFloat()
    val curTrimStart = draft.audioTrimStartMs.toFloat().coerceIn(0f, safeMaxAudioMs - 500f)
    val curTrimEnd = if (draft.audioTrimEndMs > draft.audioTrimStartMs + 500L) {
        draft.audioTrimEndMs.toFloat().coerceIn(curTrimStart + 500f, safeMaxAudioMs)
    } else {
        safeMaxAudioMs
    }
    val timelineFrac = if (playbackState.currentSurahNumber == draft.surahNumber && safeMaxAudioMs > 0f) {
        (playbackState.currentPositionMs.toFloat() / safeMaxAudioMs).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // CapCut/VN Compact Studio Top Bar with top-right gold Export pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Video Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "9:16 • $exportPresetLabel • Surah ${surah.number} ${surah.englishName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onSaveProject,
                        modifier = Modifier.testTag("save_project_button")
                    ) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save project locally",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioGold,
                            contentColor = Color(0xFF14110A)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("export_mp4_topbar_button")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Export",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Centered 9:16 Preview Stage in crisp obsidian studio frame
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerticalVideoPreviewCanvas(
                        background = draft.selectedBackground,
                        surahNumber = draft.surahNumber,
                        activeCaption = activeCaption,
                        captionStyle = captionStyle,
                        headingStyle = headingStyle,
                        showCaptions = draft.showCaptions,
                        showHeading = draft.showHeading,
                        showSafeZones = draft.showSafeZones,
                        enableDragPositioning = true,
                        onHeadingPositionChange = { fx, fy ->
                            onUpdateHeadingStyle(headingStyle.copy(positionFractionX = fx, positionFractionY = fy))
                        },
                        onCaptionPositionChange = { fx, fy ->
                            onUpdateCaptionStyle(captionStyle.copy(positionFractionX = fx, positionFractionY = fy))
                        },
                        modifier = Modifier.width(248.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.OpenWith,
                            contentDescription = null,
                            tint = StudioTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Touch & drag heading or caption anywhere",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                onUpdateHeadingStyle(headingStyle.copy(positionFractionX = 0.5f, positionFractionY = 0.25f))
                                onUpdateCaptionStyle(captionStyle.copy(positionFractionX = 0.5f, positionFractionY = 0.62f))
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("editor_center_text_btn")
                        ) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Center", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // CapCut/VN Horizontal Studio Tool Dock
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    StudioToolDockTile(
                        icon = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (playbackState.isPlaying) "Pause" else "Preview",
                        accent = StudioTeal,
                        isHighlighted = playbackState.isPlaying,
                        onClick = onTogglePlayPause,
                        testTag = "editor_play_preview_button"
                    )
                }
                item {
                    StudioToolDockTile(
                        icon = Icons.Rounded.GraphicEq,
                        label = "Surah ${surah.number}",
                        accent = StudioTeal,
                        onClick = onOpenAudio,
                        testTag = "editor_tool_surah"
                    )
                }
                item {
                    StudioToolDockTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Heading",
                        accent = StudioGold,
                        onClick = onOpenCalligraphy,
                        testTag = "editor_style_heading_btn"
                    )
                }
                item {
                    StudioToolDockTile(
                        icon = Icons.Rounded.ClosedCaption,
                        label = "Captions (${captions.size})",
                        accent = StudioGold,
                        onClick = onOpenCaptions,
                        testTag = "editor_tool_captions"
                    )
                }
                item {
                    StudioToolDockTile(
                        icon = Icons.Rounded.Wallpaper,
                        label = "Visuals",
                        accent = TrackVisualColor,
                        onClick = onOpenBackgrounds,
                        testTag = "editor_tool_visuals"
                    )
                }
                item {
                    StudioToolDockTile(
                        icon = Icons.Rounded.CropFree,
                        label = "Safe Zone",
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        isHighlighted = draft.showSafeZones,
                        onClick = { onUpdateDraft { it.copy(showSafeZones = !it.showSafeZones) } },
                        testTag = "editor_tool_safezone"
                    )
                }
            }
        }

        // VN/CapCut Multi-Track Visual Timeline Strip
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Multi-Track Timeline",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${SubtitleParser.formatDurationSimple(curTrimStart.toLong())} – ${SubtitleParser.formatDurationSimple(curTrimEnd.toLong())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTeal
                        )
                    }

                    // Visual layered tracks with live playhead hairline
                    val trimStartFrac = (curTrimStart / safeMaxAudioMs).coerceIn(0f, 1f)
                    val trimEndFrac = (curTrimEnd / safeMaxAudioMs).coerceIn(trimStartFrac, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            TimelineTrackLane(
                                label = "Visual • ${draft.selectedBackground.title}",
                                trackColor = TrackVisualColor,
                                startFrac = 0f,
                                endFrac = 1f,
                                enabled = true
                            )
                            TimelineTrackLane(
                                label = "Captions • ${captions.size} Urdu lines",
                                trackColor = StudioGold,
                                startFrac = trimStartFrac,
                                endFrac = trimEndFrac,
                                enabled = draft.showCaptions
                            )
                            TimelineTrackLane(
                                label = "Audio • ${surah.englishName} (Urdu Only)",
                                trackColor = StudioTeal,
                                startFrac = trimStartFrac,
                                endFrac = trimEndFrac,
                                enabled = true
                            )
                        }
                        // Live playhead hairline
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val px = (size.width * timelineFrac).coerceIn(1f, size.width - 1f)
                            drawLine(
                                color = Color.White,
                                start = Offset(px, 0f),
                                end = Offset(px, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawCircle(
                                color = StudioGold,
                                radius = 3.5.dp.toPx(),
                                center = Offset(px, 2.dp.toPx())
                            )
                        }
                    }

                    RangeSlider(
                        value = curTrimStart..curTrimEnd,
                        onValueChange = { range ->
                            onUpdateDraft {
                                it.copy(
                                    audioTrimStartMs = range.start.toLong(),
                                    audioTrimEndMs = range.endInclusive.toLong().coerceAtLeast(range.start.toLong() + 1000L)
                                )
                            }
                        },
                        valueRange = 0f..safeMaxAudioMs,
                        modifier = Modifier.testTag("audio_trim_slider")
                    )
                }
            }
        }

        // Project Title Input
        item {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { title -> onUpdateDraft { it.copy(title = title) } },
                label = { Text("Project Title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Licensed Background Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Background Visual", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenBackgrounds) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full Library")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LicensedBackgroundCatalog.bundledBackgrounds, key = { it.id }) { asset ->
                        FilterChip(
                            selected = draft.selectedBackground.id == asset.id,
                            onClick = { onSelectBackground(asset) },
                            label = { Text(asset.title) }
                        )
                    }
                }
            }
        }

        // Audio, Captions & Timing Controls Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Audio, Captions & Timing", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${CalligraphyCatalog.totalStyleCount} heading styles",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioGold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = StudioTeal)
                        Text("Quran Audio", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(86.dp))
                        Slider(
                            value = draft.audioVolume,
                            onValueChange = { vol -> onUpdateDraft { it.copy(audioVolume = vol) } },
                            valueRange = 0f..1.5f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${(draft.audioVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    }

                    if (draft.selectedBackground.type == BackgroundType.LOCAL_VIDEO) {
                        val maxDur = draft.backgroundDurationMs.coerceAtLeast(2000L).toFloat()
                        Text(
                            "Background Video Trim: ${SubtitleParser.formatDurationSimple(draft.trimStartMs)} – ${SubtitleParser.formatDurationSimple(draft.trimEndMs)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        RangeSlider(
                            value = draft.trimStartMs.toFloat().coerceIn(0f, maxDur)..draft.trimEndMs.toFloat().coerceIn(0f, maxDur),
                            onValueChange = { range ->
                                onUpdateDraft {
                                    it.copy(
                                        trimStartMs = range.start.toLong(),
                                        trimEndMs = range.endInclusive.toLong().coerceAtLeast(range.start.toLong() + 500L)
                                    )
                                }
                            },
                            valueRange = 0f..maxDur
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bg Video Vol", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(86.dp))
                            Slider(
                                value = draft.backgroundVolume,
                                onValueChange = { vol -> onUpdateDraft { it.copy(backgroundVolume = vol) } },
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(draft.backgroundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Arabic calligraphy Surah heading", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = draft.showHeading,
                            onCheckedChange = { show -> onUpdateDraft { it.copy(showHeading = show) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Burn synchronized Urdu captions", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = draft.showCaptions,
                            onCheckedChange = { show -> onUpdateDraft { it.copy(showCaptions = show) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Reels/Shorts safe-zone guide", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = draft.showSafeZones,
                            onCheckedChange = { show -> onUpdateDraft { it.copy(showSafeZones = show) } }
                        )
                    }
                }
            }
        }

        // Primary Real MP4 Export Button
        item {
            Button(
                onClick = onStartExport,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioGold,
                    contentColor = Color(0xFF14110A)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("export_mp4_button")
            ) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Render & Export MP4 ($exportPresetLabel)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun StudioToolDockTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isHighlighted) accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .width(64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimelineTrackLane(
    label: String,
    trackColor: Color,
    startFrac: Float,
    endFrac: Float,
    enabled: Boolean
) {
    val safeAlpha = if (enabled) 0.28f else 0.10f
    val borderAlpha = if (enabled) 0.78f else 0.25f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (startFrac > 0.01f) {
                Spacer(modifier = Modifier.weight(startFrac))
            }
            Box(
                modifier = Modifier
                    .weight((endFrac - startFrac).coerceAtLeast(0.08f))
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(trackColor.copy(alpha = safeAlpha))
                    .border(1.dp, trackColor.copy(alpha = borderAlpha), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (1f - endFrac > 0.01f) {
                Spacer(modifier = Modifier.weight((1f - endFrac).coerceAtLeast(0.01f)))
            }
        }
    }
}

