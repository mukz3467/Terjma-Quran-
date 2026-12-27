package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioPlaybackState
import com.example.captions.SubtitleParser
import com.example.captions.UrduSpeechRecognizerHelper
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.BackgroundAsset
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.CaptionColorCustomizerContent
import com.example.ui.components.CaptionVoiceSyncCard
import com.example.ui.components.VerticalVideoPreviewCanvas
import com.example.ui.theme.UrduFontChoice
import com.example.ui.theme.urduTextStyle

@Composable
fun CaptionEditorScreen(
    surahNumber: Int,
    background: BackgroundAsset,
    playbackState: AudioPlaybackState,
    captions: List<CaptionSegmentEntity>,
    captionStyle: CaptionStyleEntity,
    headingStyle: SurahHeadingStyleEntity = SurahHeadingStyleEntity.defaultFor(surahNumber),
    isBusy: Boolean,
    vadProgress: Float,
    whisperConfigured: Boolean,
    onFetchAndAlignJalandhari: (Int) -> Unit,
    onRunSelfHostedWhisper: (Int) -> Unit,
    onImportSubtitles: (Int, Uri) -> Unit,
    onAddDictatedUrdu: (String) -> Unit,
    onAddManualCaption: (Int) -> Unit,
    onUpdateCaption: (CaptionSegmentEntity) -> Unit,
    onDeleteCaption: (Long) -> Unit,
    onSplitCaption: (CaptionSegmentEntity) -> Unit,
    onMergeCaptions: (CaptionSegmentEntity, CaptionSegmentEntity) -> Unit,
    onUpdateStyle: (CaptionStyleEntity) -> Unit,
    onApplyStyleToAllSurahs: (CaptionStyleEntity) -> Unit = {},
    onBakeSyncOffset: (Int, Long) -> Unit = { _, _ -> },
    onSnapCaptionToVoice: (CaptionSegmentEntity) -> Unit = {},
    onUpdateHeadingStyle: (SurahHeadingStyleEntity) -> Unit = {},
    onOpenCaptionStyleLibrary: () -> Unit = {},
    onSeekAndPlay: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val surah = QuranSurahCatalog.byNumber(surahNumber)
    val fontChoice = UrduFontChoice.fromId(captionStyle.fontId)

    val speechHelper = remember {
        UrduSpeechRecognizerHelper(context) { urduPhrase ->
            onAddDictatedUrdu(urduPhrase)
        }
    }
    val sttState by speechHelper.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { speechHelper.stopListening() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechHelper.startListening()
        } else {
            onNotify("Microphone permission is required for live Urdu speech-to-text dictation.")
        }
    }

    val subtitleImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportSubtitles(surahNumber, uri)
    }

    val activeCaption = remember(
        captions,
        playbackState.currentPositionMs,
        playbackState.durationMs,
        playbackState.currentSurahNumber,
        playbackState.isPlaying,
        captionStyle.syncOffsetMs
    ) {
        if (playbackState.currentSurahNumber == surahNumber) {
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

    var editingId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Urdu Caption Editor", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${surah.number}. ${surah.englishName} (${surah.urduName}) • Proper Urdu Nastaliq script",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Live 9:16 Preview + Quick Caption Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                VerticalVideoPreviewCanvas(
                    background = background,
                    surahNumber = surahNumber,
                    activeCaption = activeCaption,
                    captionStyle = captionStyle,
                    headingStyle = headingStyle,
                    showCaptions = true,
                    enableDragPositioning = true,
                    onHeadingPositionChange = { fx, fy ->
                        onUpdateHeadingStyle(headingStyle.copy(positionFractionX = fx, positionFractionY = fy))
                    },
                    onCaptionPositionChange = { fx, fy ->
                        onUpdateStyle(captionStyle.copy(positionFractionX = fx, positionFractionY = fy))
                    },
                    modifier = Modifier.width(142.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onFetchAndAlignJalandhari(surahNumber) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fetch_jalandhari_captions_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Load & Sync Urdu", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (sttState.isListening) {
                                speechHelper.stopListening()
                            } else if (granted) {
                                speechHelper.startListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("urdu_mic_stt_button")
                    ) {
                        Icon(
                            if (sttState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (sttState.isListening) "Stop Urdu Mic" else "Live Urdu STT", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { subtitleImportLauncher.launch(arrayOf("text/*", "application/x-subrip")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import SRT/TXT", maxLines = 1)
                    }
                    if (whisperConfigured) {
                        OutlinedButton(
                            onClick = { onRunSelfHostedWhisper(surahNumber) },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Self-Hosted Whisper", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (isBusy && vadProgress in 0.01f..0.99f) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Analyzing audio speech pauses (${(vadProgress * 100).toInt()}%)...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(progress = { vadProgress }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (sttState.isListening || sttState.partialUrduText.isNotBlank() || sttState.errorMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sttState.partialUrduText.ifBlank {
                            sttState.errorMessage ?: "Listening in Urdu (ur-PK)..."
                        },
                        style = urduTextStyle(fontChoice, 16f, MaterialTheme.colorScheme.onSecondaryContainer),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Exact Voice-to-Caption Sync Controls
        item {
            CaptionVoiceSyncCard(
                captionStyle = captionStyle,
                currentAudioPosMs = if (playbackState.currentSurahNumber == surahNumber) playbackState.currentPositionMs else 0L,
                firstCaptionStartMs = captions.minOfOrNull { it.startMs },
                isPlaying = playbackState.currentSurahNumber == surahNumber && playbackState.isPlaying,
                onUpdateOffset = { newOffset -> onUpdateStyle(captionStyle.copy(syncOffsetMs = newOffset)) },
                onBakeShiftToTimestamps = { offsetMs -> onBakeSyncOffset(surahNumber, offsetMs) }
            )
        }

        // Typography & Full Font/Gradient/Glow/Box Colors Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Urdu Caption Fonts & Colors (1,920 Styles)", style = MaterialTheme.typography.titleMedium)

                    Button(
                        onClick = onOpenCaptionStyleLibrary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_caption_style_library_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse 1,920 Caption Styles & Colors")
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(UrduFontChoice.entries) { choice ->
                            FilterChip(
                                selected = captionStyle.fontId == choice.id,
                                onClick = { onUpdateStyle(captionStyle.copy(fontId = choice.id)) },
                                label = {
                                    Text("${choice.urduSample}  ${choice.displayName.substringBefore(" ")}")
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Font Size", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
                        Slider(
                            value = captionStyle.fontSizeSp,
                            onValueChange = { onUpdateStyle(captionStyle.copy(fontSizeSp = it)) },
                            valueRange = 18f..42f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${captionStyle.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Vertical Pos", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
                        Slider(
                            value = captionStyle.positionFractionY,
                            onValueChange = { onUpdateStyle(captionStyle.copy(positionFractionY = it)) },
                            valueRange = 0.22f..0.84f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${(captionStyle.positionFractionY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    }

                    CaptionColorCustomizerContent(
                        style = captionStyle,
                        onStyleChange = onUpdateStyle,
                        onApplyColorsToAllSurahs = onApplyStyleToAllSurahs
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Surah header in video", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = captionStyle.showSurahHeader,
                            onCheckedChange = { onUpdateStyle(captionStyle.copy(showSurahHeader = it)) }
                        )
                    }
                }
            }
        }

        // Caption Segments Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Captions (${captions.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = { onAddManualCaption(surahNumber) },
                    modifier = Modifier.testTag("add_manual_caption_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Line")
                }
            }
        }

        if (captions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "No Urdu captions yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Tap 'Load & Sync Urdu' to fetch Maulana Fateh Muhammad Jalandhari's exact Urdu script and align it to audio speech pauses, import an SRT file, or use Live Urdu STT.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        items(captions, key = { it.id }) { segment ->
            val isEditing = editingId == segment.id
            var draftText by remember(segment.id, segment.urduText) { mutableStateOf(segment.urduText) }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${SubtitleParser.formatTimeMs(segment.startMs)} → ${SubtitleParser.formatTimeMs(segment.endMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onSnapCaptionToVoice(segment) },
                                modifier = Modifier.testTag("snap_caption_${segment.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = "Lock this caption line to live voice position",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onSeekAndPlay((segment.startMs + captionStyle.syncOffsetMs).coerceAtLeast(0L)) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Jump to caption start")
                            }
                            IconButton(onClick = { onSplitCaption(segment) }) {
                                Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = "Split caption line")
                            }
                            val idx = captions.indexOfFirst { it.id == segment.id }
                            if (idx >= 0 && idx < captions.lastIndex) {
                                IconButton(
                                    onClick = { onMergeCaptions(segment, captions[idx + 1]) },
                                    modifier = Modifier.testTag("merge_caption_${segment.id}")
                                ) {
                                    Icon(Icons.Rounded.Merge, contentDescription = "Merge with next caption")
                                }
                            }
                            IconButton(onClick = { onDeleteCaption(segment.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete caption")
                            }
                        }
                    }

                    if (isEditing) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            textStyle = urduTextStyle(fontChoice, 17f),
                            label = { Text("Urdu Script Text") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateCaption(segment.copy(startMs = (segment.startMs - 300L).coerceAtLeast(0L)))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Start -0.3s") }
                            OutlinedButton(
                                onClick = {
                                    onUpdateCaption(segment.copy(startMs = segment.startMs + 300L))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Start +0.3s") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateCaption(segment.copy(endMs = (segment.endMs - 300L).coerceAtLeast(segment.startMs + 400L)))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("End -0.3s") }
                            OutlinedButton(
                                onClick = {
                                    onUpdateCaption(segment.copy(endMs = segment.endMs + 300L))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("End +0.3s") }
                        }
                        Button(
                            onClick = {
                                onUpdateCaption(segment.copy(urduText = draftText.trim()))
                                editingId = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Caption")
                        }
                    } else {
                        Text(
                            text = segment.urduText,
                            style = urduTextStyle(fontChoice, 17f, MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editingId = segment.id }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
