package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.captions.SubtitleParser
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.StudioPreferences
import com.example.data.local.SurahAudioEntity
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.StyledUrduCaptionBox
import com.example.ui.components.SurahBadge
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NotoNastaliqUrduFamily
import java.io.File

@Composable
fun AudioLibraryScreen(
    playbackState: AudioPlaybackState,
    records: List<SurahAudioEntity>,
    preferences: StudioPreferences,
    activeCaptions: List<CaptionSegmentEntity> = emptyList(),
    captionsLoading: Boolean = false,
    captionsError: String? = null,
    captionStyle: CaptionStyleEntity = CaptionStyleEntity(surahNumber = playbackState.currentSurahNumber),
    onRetryAutoCaptions: (Int) -> Unit = {},
    onOpenCaptionStyles: () -> Unit = {},
    onPlaySurah: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onImportAudioForSurah: (Int, Uri) -> Unit,
    onBatchImportFolder: (Uri) -> Unit,
    onDownloadOffline: (Int) -> Unit,
    onOpenCaptions: (Int) -> Unit,
    onOpenEditor: (Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var pendingSurahImport by remember { mutableStateOf<Int?>(null) }

    val singleAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingSurahImport
        if (uri != null && target != null) {
            onImportAudioForSurah(target, uri)
        }
        pendingSurahImport = null
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onBatchImportFolder(uri)
        }
    }

    val recordMap = remember(records) { records.associateBy { it.surahNumber } }
    val filters = listOf("All", "Offline", "Favorites", "Makki", "Madani")
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    val filteredSurahs = remember(searchQuery, selectedFilter, recordMap) {
        QuranSurahCatalog.allSurahs.filter { surah ->
            val rec = recordMap[surah.number]
            val hasOffline = !rec?.localAudioUri.isNullOrBlank() ||
                (!rec?.offlineFilePath.isNullOrBlank() && File(rec.offlineFilePath).exists())
            val matchesQuery = searchQuery.isBlank() ||
                surah.englishName.contains(searchQuery, ignoreCase = true) ||
                surah.englishMeaning.contains(searchQuery, ignoreCase = true) ||
                surah.urduName.contains(searchQuery, ignoreCase = true) ||
                surah.number.toString() == searchQuery.trim()
            val matchesFilter = when (selectedFilter) {
                "Offline" -> hasOffline
                "Favorites" -> rec?.isFavorite == true
                "Makki" -> surah.revelationType == "Makki"
                "Madani" -> surah.revelationType == "Madani"
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Urdu Quran Audio",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "${QuranSurahCatalog.TRANSLATION_AUTHOR} • Voice: ${QuranSurahCatalog.NARRATOR_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "All 114 Surahs Ready • Urdu Translation Only (No Arabic Recitation)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Clean Source Status & Local Override Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "114 Surahs Streaming Ready",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "Tap any Surah below to stream Urdu-only translation audio directly (Archive.org mirror of The Choice). You can also save tracks offline or import your own local MP3s.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { folderLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_import_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Audio Folder", maxLines = 1)
                    }
                }
            }
        }

        // Inline Playback Error Banner (never silent!)
        playbackState.errorMessage?.let { err ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Active Player Seek & Speed Card
        if (playbackState.hasActiveMedia) {
            item {
                val activeSurah = QuranSurahCatalog.byNumber(playbackState.currentSurahNumber)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${activeSurah.number}. ${activeSurah.englishName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = when {
                                        playbackState.isBuffering -> "Buffering stream..."
                                        playbackState.isPlaying -> if (playbackState.isStreaming) "Playing online stream" else "Playing offline audio"
                                        else -> "Paused"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            Text(
                                text = activeSurah.urduName,
                                fontFamily = NotoNastaliqUrduFamily,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Live Auto-Synced Urdu Caption Box directly on screen while audio plays
                        val currentCaption = remember(
                            activeCaptions,
                            playbackState.currentPositionMs,
                            playbackState.durationMs,
                            playbackState.currentSurahNumber,
                            captionStyle.syncOffsetMs
                        ) {
                            SubtitleParser.findActiveCaption(
                                captions = activeCaptions,
                                positionMs = playbackState.currentPositionMs,
                                actualDurationMs = playbackState.durationMs,
                                syncOffsetMs = captionStyle.syncOffsetMs,
                                showFallbackBeforeStart = false
                            )
                        }
                        val captionIndex = if (currentCaption != null) {
                            (activeCaptions.indexOfFirst { it.id == currentCaption.id } + 1).coerceAtLeast(1)
                        } else 0

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF10151F), Color(0xFF171E2C))
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = GoldBright.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("live_audio_caption_box")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (activeCaptions.isNotEmpty())
                                            "LIVE URDU CAPTION • $captionIndex/${activeCaptions.size}"
                                        else
                                            "AUTO URDU CAPTION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (captionsError != null) {
                                            IconButton(
                                                onClick = { onRetryAutoCaptions(activeSurah.number) },
                                                modifier = Modifier.testTag("retry_auto_caption_btn")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    contentDescription = "Retry auto captions",
                                                    tint = GoldBright,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = onOpenCaptionStyles,
                                            modifier = Modifier.testTag("open_caption_styles_from_player")
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = "Choose from 1,920 Urdu caption styles",
                                                tint = GoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenCaptions(activeSurah.number) },
                                            modifier = Modifier.testTag("open_caption_editor_from_player")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ClosedCaption,
                                                contentDescription = "Edit Urdu captions",
                                                tint = Color(0xFFF2EDE3),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                when {
                                    captionsLoading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = GoldBright
                                            )
                                            Text(
                                                text = "Loading Urdu captions for ${activeSurah.englishName}...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE8E2D5)
                                            )
                                        }
                                    }
                                    currentCaption != null -> {
                                        StyledUrduCaptionBox(
                                            text = currentCaption.urduText,
                                            style = captionStyle,
                                            fontSizeScale = 0.74f,
                                            maxLines = 4,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("live_audio_caption_text")
                                        )
                                    }
                                    captionsError != null -> {
                                        Text(
                                            text = captionsError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFB4AB),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    activeCaptions.isNotEmpty() -> {
                                        val firstStart = activeCaptions.minOfOrNull { it.startMs } ?: 0L
                                        val startLabel = SubtitleParser.formatTimeMs((firstStart + captionStyle.syncOffsetMs).coerceAtLeast(0L))
                                        Text(
                                            text = "Synced to voice — first caption appears at $startLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldBright.copy(alpha = 0.88f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = "Tap the CC button or Retry to load Urdu script captions.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE8E2D5),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Slider(
                            value = playbackState.currentPositionMs.toFloat()
                                .coerceIn(0f, playbackState.durationMs.coerceAtLeast(1000L).toFloat()),
                            onValueChange = { onSeek(it.toLong()) },
                            valueRange = 0f..playbackState.durationMs.coerceAtLeast(1000L).toFloat()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                SubtitleParser.formatDurationSimple(playbackState.currentPositionMs),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                SubtitleParser.formatDurationSimple(playbackState.durationMs),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(speeds) { speed ->
                                FilterChip(
                                    selected = playbackState.playbackSpeed == speed,
                                    onClick = { onSetSpeed(speed) },
                                    label = { Text("${speed}x") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by Surah name or number (1–114)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("surah_search_input")
            )
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }
        }

        // Complete 114 Surah List
        items(filteredSurahs, key = { it.number }) { surah ->
            val rec = recordMap[surah.number]
            val isOffline = !rec?.localAudioUri.isNullOrBlank() ||
                (!rec?.offlineFilePath.isNullOrBlank() && File(rec.offlineFilePath).exists())
            val isCurrent = playbackState.currentSurahNumber == surah.number && playbackState.hasActiveMedia
            val durMs = rec?.durationMs?.takeIf { it > 0L } ?: ArchiveUrduAudioCatalog.durationMsFor(surah.number)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (isCurrent) onTogglePlayPause() else onPlaySurah(surah.number)
                    }
                    .testTag("surah_row_${surah.number}"),
                color = if (isCurrent) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SurahBadge(number = surah.number, isImported = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = surah.englishName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = surah.urduName,
                                    fontFamily = NotoNastaliqUrduFamily,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${surah.englishMeaning} • ${surah.revelationType} • ${SubtitleParser.formatDurationSimple(durMs)} • ${if (isOffline) "Offline" else "Stream"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (rec != null && rec.lastPositionMs > 1000L) {
                                Text(
                                    text = "Resume at ${SubtitleParser.formatDurationSimple(rec.lastPositionMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (isCurrent) onTogglePlayPause() else onPlaySurah(surah.number)
                                },
                                modifier = Modifier.testTag("play_surah_${surah.number}")
                            ) {
                                if (isCurrent && playbackState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isCurrent && playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Surah ${surah.englishName}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (!isOffline) {
                                IconButton(onClick = { onDownloadOffline(surah.number) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Save Surah ${surah.englishName} offline"
                                    )
                                }
                            }
                            IconButton(onClick = {
                                pendingSurahImport = surah.number
                                singleAudioLauncher.launch(arrayOf("audio/*"))
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.AudioFile,
                                    contentDescription = "Import local MP3 for Surah ${surah.englishName}"
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(surah.number) }) {
                                Icon(
                                    imageVector = if (rec?.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite Surah ${surah.englishName}",
                                    tint = if (rec?.isFavorite == true) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onOpenCaptions(surah.number) }) {
                                Icon(
                                    imageVector = Icons.Rounded.ClosedCaption,
                                    contentDescription = "Edit Urdu captions for ${surah.englishName}"
                                )
                            }
                            IconButton(onClick = { onOpenEditor(surah.number) }) {
                                Icon(
                                    imageVector = Icons.Rounded.MovieCreation,
                                    contentDescription = "Create video for ${surah.englishName}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}
