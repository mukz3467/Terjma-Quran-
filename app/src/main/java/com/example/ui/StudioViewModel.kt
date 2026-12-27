package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TarjumaApp
import com.example.audio.AudioPlaybackController
import com.example.audio.AudioPlaybackState
import com.example.captions.AudioVadSegmenter
import com.example.captions.QuranUrduTextApi
import com.example.captions.SelfHostedWhisperClient
import com.example.captions.SubtitleParser
import com.example.data.local.CaptionSegmentEntity
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.FavoriteStyleEntity
import com.example.data.local.ImportedBackgroundEntity
import com.example.data.local.SavedColorPaletteEntity
import com.example.data.local.StudioPreferences
import com.example.data.local.SurahAudioEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.data.model.BackgroundAsset
import com.example.data.model.BackgroundType
import com.example.data.model.CalligraphyStylePreset
import com.example.data.model.LicensedBackgroundCatalog
import com.example.data.model.QuranSurahCatalog
import com.example.video.ExportRequest
import com.example.video.TarjumaVideoExporter
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

data class ExportUiState(
    val isExporting: Boolean = false,
    val progressPercent: Int = 0,
    val statusText: String = "",
    val lastExportedFile: ExportedVideoEntity? = null,
    val errorMessage: String? = null
)

data class EditorDraftState(
    val surahNumber: Int = 1,
    val title: String = "Surah Al-Fatihah Reflection",
    val selectedBackground: BackgroundAsset = LicensedBackgroundCatalog.bundledBackgrounds.first(),
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 30_000L,
    val audioTrimStartMs: Long = 0L,
    val audioTrimEndMs: Long = 0L,
    val backgroundDurationMs: Long = 30_000L,
    val audioVolume: Float = 1.0f,
    val backgroundVolume: Float = 0.0f,
    val showCaptions: Boolean = true,
    val showHeading: Boolean = true,
    val showSafeZones: Boolean = false
)

@kotlinx.coroutines.ExperimentalCoroutinesApi
class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TarjumaApp
    private val db = app.database
    val preferencesFlow: StateFlow<StudioPreferences> = app.preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences())

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val audioController = AudioPlaybackController(
        context = application,
        onPositionPersist = { surah, posMs, durMs ->
            viewModelScope.launch(Dispatchers.IO) {
                val existing = db.surahAudioDao().getBySurah(surah) ?: SurahAudioEntity(surahNumber = surah)
                db.surahAudioDao().upsert(
                    existing.copy(
                        lastPositionMs = posMs,
                        durationMs = if (durMs > 0L) durMs else existing.durationMs,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
                app.preferences.setLastSurahNumber(surah)
            }
        },
        onPlaybackError = { msg -> notifyMessage(msg) }
    )

    val playbackState: StateFlow<AudioPlaybackState> = audioController.state

    val surahAudioRecords: StateFlow<List<SurahAudioEntity>> =
        db.surahAudioDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<VideoProjectEntity>> =
        db.projectDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportedVideos: StateFlow<List<ExportedVideoEntity>> =
        db.exportedVideoDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importedBackgrounds: StateFlow<List<ImportedBackgroundEntity>> =
        db.importedBackgroundDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSurahForCaptions = MutableStateFlow(1)
    val selectedSurahForCaptions: StateFlow<Int> = _selectedSurahForCaptions.asStateFlow()

    val currentCaptions: StateFlow<List<CaptionSegmentEntity>> =
        _selectedSurahForCaptions
            .flatMapLatest { surahNum -> db.captionDao().observeBySurah(surahNum) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentCaptionStyle: StateFlow<CaptionStyleEntity?> =
        _selectedSurahForCaptions
            .flatMapLatest { surahNum -> db.captionDao().observeStyle(surahNum) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allHeadingStyles: StateFlow<List<SurahHeadingStyleEntity>> =
        db.headingStyleDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentHeadingStyle: StateFlow<SurahHeadingStyleEntity?> =
        _selectedSurahForCaptions
            .flatMapLatest { surahNum -> db.headingStyleDao().observeBySurah(surahNum) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val favoritesAndRecents: StateFlow<List<FavoriteStyleEntity>> =
        db.headingStyleDao().observeFavoritesAndRecents()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPalettes: StateFlow<List<SavedColorPaletteEntity>> =
        db.headingStyleDao().observePalettes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editorDraft = MutableStateFlow(EditorDraftState())
    val editorDraft: StateFlow<EditorDraftState> = _editorDraft.asStateFlow()

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _vadProgress = MutableStateFlow(0f)
    val vadProgress: StateFlow<Float> = _vadProgress.asStateFlow()

    private val _captionsLoadingSurah = MutableStateFlow<Int?>(null)
    val captionsLoadingSurah: StateFlow<Int?> = _captionsLoadingSurah.asStateFlow()

    private val _captionsError = MutableStateFlow<String?>(null)
    val captionsError: StateFlow<String?> = _captionsError.asStateFlow()

    private val inFlightCaptionFetches = mutableSetOf<Int>()

    private val exporter = TarjumaVideoExporter(application)

    init {
        audioController.connect()
        ensureCaptionsLoadedForSurah(1)
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun notifyMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectSurahContext(surahNumber: Int) {
        val safe = surahNumber.coerceIn(1, 114)
        _selectedSurahForCaptions.value = safe
        val info = QuranSurahCatalog.byNumber(safe)
        _editorDraft.update {
            it.copy(
                surahNumber = safe,
                title = "Surah ${info.englishName} (${info.urduName})"
            )
        }
        ensureCaptionsLoadedForSurah(safe)
    }

    // region Audio Import & Playback

    fun resolveAudioUri(surahNumber: Int, records: List<SurahAudioEntity>, prefs: StudioPreferences): String? {
        val record = records.firstOrNull { it.surahNumber == surahNumber }
        val offlinePath = record?.offlineFilePath
        if (!offlinePath.isNullOrBlank()) {
            val f = File(offlinePath)
            if (f.exists() && f.length() > 1024L) return Uri.fromFile(f).toString()
        }
        val localUri = record?.localAudioUri
        if (!localUri.isNullOrBlank()) {
            return localUri
        }
        val customUrl = record?.authorizedStreamUrl
        if (!customUrl.isNullOrBlank()) {
            return customUrl
        }
        if (prefs.authorizedBaseAudioUrl.startsWith("https://")) {
            val padded = surahNumber.toString().padStart(3, '0')
            val base = prefs.authorizedBaseAudioUrl.trimEnd('/')
            return "$base/$padded.mp3"
        }
        return ArchiveUrduAudioCatalog.urlFor(surahNumber)
    }

    fun playSurah(surahNumber: Int, restart: Boolean = false) {
        viewModelScope.launch {
            val records = surahAudioRecords.value
            val prefs = preferencesFlow.first()
            val uri = resolveAudioUri(surahNumber, records, prefs)
            if (uri == null) {
                notifyMessage("Unable to resolve audio for Surah $surahNumber.")
                return@launch
            }
            val rec = records.firstOrNull { it.surahNumber == surahNumber }
            val expectedDur = rec?.durationMs?.takeIf { it > 0L } ?: ArchiveUrduAudioCatalog.durationMsFor(surahNumber)
            val resumePos = if (restart) 0L else rec?.lastPositionMs ?: 0L
            selectSurahContext(surahNumber)
            audioController.playSurah(
                surahNumber = surahNumber,
                audioUri = uri,
                resumePositionMs = resumePos,
                expectedDurationMs = expectedDur,
                speed = prefs.playbackSpeed
            )
        }
    }

    fun togglePlayPause() {
        if (!playbackState.value.hasActiveMedia) {
            playSurah(playbackState.value.currentSurahNumber)
        } else {
            audioController.togglePlayPause()
        }
    }

    fun seekAudio(positionMs: Long) = audioController.seekTo(positionMs)

    fun skipSurah(delta: Int) {
        val next = (playbackState.value.currentSurahNumber + delta).coerceIn(1, 114)
        playSurah(next, restart = true)
    }

    fun setPlaybackSpeed(speed: Float) {
        audioController.setPlaybackSpeed(speed)
        viewModelScope.launch { app.preferences.setPlaybackSpeed(speed) }
    }

    fun toggleFavorite(surahNumber: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.surahAudioDao().getBySurah(surahNumber) ?: SurahAudioEntity(surahNumber = surahNumber)
            db.surahAudioDao().upsert(existing.copy(isFavorite = !existing.isFavorite))
        }
    }

    fun importAudioForSurah(surahNumber: Int, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val duration = extractDurationMs(uri)
            val existing = db.surahAudioDao().getBySurah(surahNumber) ?: SurahAudioEntity(surahNumber = surahNumber)
            db.surahAudioDao().upsert(
                existing.copy(
                    localAudioUri = uri.toString(),
                    durationMs = duration,
                    isOfflinePermitted = true,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            val info = QuranSurahCatalog.byNumber(surahNumber)
            notifyMessage("Linked Urdu audio for ${info.number}. ${info.englishName} (${SubtitleParser.formatDurationSimple(duration)}).")
        }
    }

    fun batchImportAudioFolder(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val folder = DocumentFile.fromTreeUri(app, treeUri)
            val files = folder?.listFiles()?.filter { it.isFile && (it.name?.endsWith(".mp3", true) == true || it.name?.endsWith(".m4a", true) == true || it.name?.endsWith(".wav", true) == true) }.orEmpty()
            var matched = 0
            val numRegex = Regex("""(\d{1,3})""")
            for (file in files) {
                val name = file.name ?: continue
                val match = numRegex.find(name) ?: continue
                val surahNum = match.groupValues[1].toIntOrNull() ?: continue
                if (surahNum in 1..114) {
                    val dur = extractDurationMs(file.uri)
                    val existing = db.surahAudioDao().getBySurah(surahNum) ?: SurahAudioEntity(surahNumber = surahNum)
                    db.surahAudioDao().upsert(
                        existing.copy(
                            localAudioUri = file.uri.toString(),
                            durationMs = dur,
                            isOfflinePermitted = true,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    matched++
                }
            }
            _isBusy.value = false
            notifyMessage(
                if (matched > 0) "Matched and linked $matched Surah audio files from folder."
                else "No audio files numbered 001–114 were found in the selected folder."
            )
        }
    }

    private suspend fun downloadStreamToLocalCache(surahNumber: Int, streamUrl: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(app.filesDir, "audio").apply { mkdirs() }
                val target = File(dir, "surah_${surahNumber.toString().padStart(3, '0')}.mp3")
                if (target.exists() && target.length() > 10_000L) {
                    return@withContext Result.success(target)
                }
                val temp = File(dir, "surah_${surahNumber.toString().padStart(3, '0')}.tmp")
                val req = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "TarjumaStudio/1.0 (Android)")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${res.code}"))
                    }
                    val body = res.body ?: return@withContext Result.failure(IllegalStateException("Empty stream body"))
                    body.byteStream().use { input ->
                        FileOutputStream(temp).use { output -> input.copyTo(output) }
                    }
                }
                if (temp.length() < 1024L) {
                    temp.delete()
                    return@withContext Result.failure(IllegalStateException("Downloaded audio file was empty"))
                }
                if (target.exists()) target.delete()
                temp.renameTo(target)
                val dur = extractDurationMs(Uri.fromFile(target))
                val existing = db.surahAudioDao().getBySurah(surahNumber) ?: SurahAudioEntity(surahNumber = surahNumber)
                db.surahAudioDao().upsert(
                    existing.copy(
                        offlineFilePath = target.absolutePath,
                        durationMs = if (dur > 0L) dur else ArchiveUrduAudioCatalog.durationMsFor(surahNumber),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
                Result.success(target)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    fun downloadSurahOfflineIfPermitted(surahNumber: Int) {
        viewModelScope.launch {
            val prefs = preferencesFlow.first()
            val streamUrl = resolveAudioUri(surahNumber, surahAudioRecords.value, prefs)
            if (streamUrl == null || !streamUrl.startsWith("https://")) {
                notifyMessage("Surah $surahNumber is already stored locally on your device.")
                return@launch
            }
            _isBusy.value = true
            val res = downloadStreamToLocalCache(surahNumber, streamUrl)
            _isBusy.value = false
            res.onSuccess {
                notifyMessage("Saved Surah $surahNumber for offline playback.")
            }.onFailure { err ->
                notifyMessage("Offline download failed: ${err.localizedMessage ?: "Network error"}")
            }
        }
    }

    // endregion

    // region Captions & Alignment

    /**
     * Instantly ensures authentic Maulana Fateh Muhammad Jalandhari Urdu captions are cached in Room
     * for the selected Surah whenever audio plays or the user opens captions/studio.
     * Never blocks waiting to download the full MP3 file.
     */
    fun ensureCaptionsLoadedForSurah(surahNumber: Int, forceRefresh: Boolean = false) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        synchronized(inFlightCaptionFetches) {
            if (!forceRefresh && inFlightCaptionFetches.contains(safeSurah)) return
            inFlightCaptionFetches.add(safeSurah)
        }
        viewModelScope.launch {
            try {
                if (!forceRefresh) {
                    val existing = withContext(Dispatchers.IO) { db.captionDao().getBySurah(safeSurah) }
                    if (existing.isNotEmpty()) {
                        if (_selectedSurahForCaptions.value == safeSurah) {
                            _captionsError.value = null
                        }
                        return@launch
                    }
                }
                _captionsLoadingSurah.value = safeSurah
                _captionsError.value = null

                val textResult = QuranUrduTextApi.fetchJalandhariUrduAyahs(safeSurah)
                textResult.onFailure { err ->
                    if (_selectedSurahForCaptions.value == safeSurah) {
                        _captionsError.value = "Auto-caption load failed: ${err.localizedMessage ?: "Check internet connection"}"
                    }
                    return@launch
                }

                val urduLines = textResult.getOrThrow()
                val recDur = withContext(Dispatchers.IO) {
                    db.surahAudioDao().getBySurah(safeSurah)?.durationMs ?: 0L
                }
                val liveDur = if (playbackState.value.currentSurahNumber == safeSurah) {
                    playbackState.value.durationMs
                } else 0L
                val catalogDur = ArchiveUrduAudioCatalog.durationMsFor(safeSurah)
                val finalDur = when {
                    liveDur > 1000L -> liveDur
                    recDur > 1000L -> recDur
                    catalogDur > 1000L -> catalogDur
                    else -> urduLines.size * 5000L
                }

                val segments = SubtitleParser.alignLinesToWindows(
                    surahNumber = safeSurah,
                    urduLines = urduLines,
                    totalDurationMs = finalDur,
                    vadWindows = emptyList(),
                    source = "jalandhry_api"
                )
                withContext(Dispatchers.IO) {
                    db.captionDao().clearForSurah(safeSurah)
                    db.captionDao().upsertAll(segments)
                }
                if (_selectedSurahForCaptions.value == safeSurah) {
                    _captionsError.value = null
                }
            } finally {
                synchronized(inFlightCaptionFetches) {
                    inFlightCaptionFetches.remove(safeSurah)
                }
                if (_captionsLoadingSurah.value == safeSurah) {
                    _captionsLoadingSurah.value = null
                }
            }
        }
    }

    fun fetchAndAlignJalandhariUrdu(surahNumber: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            _vadProgress.value = 0f
            _captionsError.value = null
            val textResult = QuranUrduTextApi.fetchJalandhariUrduAyahs(surahNumber)
            textResult.onFailure { err ->
                _isBusy.value = false
                val msg = "Could not fetch Jalandhari Urdu text: ${err.localizedMessage ?: "Check connection"}"
                _captionsError.value = msg
                notifyMessage(msg)
                return@launch
            }
            val urduLines = textResult.getOrThrow()
            val prefs = preferencesFlow.first()
            val audioUriStr = resolveAudioUri(surahNumber, surahAudioRecords.value, prefs)
            val catalogDur = ArchiveUrduAudioCatalog.durationMsFor(surahNumber)
            val knownDur = surahAudioRecords.value.firstOrNull { it.surahNumber == surahNumber }?.durationMs
                ?.takeIf { it > 0L } ?: catalogDur
            var finalDur = if (knownDur > 0) knownDur else (urduLines.size * 5000L)

            // 1. Immediately insert Urdu captions so user sees them on screen right away!
            val immediateSegments = SubtitleParser.alignLinesToWindows(
                surahNumber = surahNumber,
                urduLines = urduLines,
                totalDurationMs = finalDur,
                vadWindows = emptyList(),
                source = "jalandhry_api"
            )
            withContext(Dispatchers.IO) {
                db.captionDao().clearForSurah(surahNumber)
                db.captionDao().upsertAll(immediateSegments)
            }

            // 2. If audio is already stored locally, optionally refine timestamps using real PCM speech pauses
            var vadWindows = emptyList<com.example.captions.SpeechSegmentWindow>()
            val localUriForVad = audioUriStr?.takeIf {
                it.startsWith("content://") || it.startsWith("file://")
            }

            if (localUriForVad != null) {
                val vad = AudioVadSegmenter.detectSpeechWindows(app, Uri.parse(localUriForVad)) { p ->
                    _vadProgress.value = p
                }
                vad.onSuccess { (dur, windows) ->
                    if (dur > 0) finalDur = dur
                    vadWindows = windows
                }
                if (vadWindows.isNotEmpty()) {
                    val refined = SubtitleParser.alignLinesToWindows(
                        surahNumber = surahNumber,
                        urduLines = urduLines,
                        totalDurationMs = finalDur,
                        vadWindows = vadWindows,
                        source = "vad_aligned"
                    )
                    withContext(Dispatchers.IO) {
                        db.captionDao().clearForSurah(surahNumber)
                        db.captionDao().upsertAll(refined)
                    }
                }
            }

            _isBusy.value = false
            _vadProgress.value = 1f
            notifyMessage(
                if (vadWindows.isNotEmpty())
                    "Loaded ${immediateSegments.size} Urdu captions aligned to ${vadWindows.size} speech pauses."
                else
                    "Loaded ${immediateSegments.size} Urdu captions for Surah $surahNumber."
            )
        }
    }

    fun runSelfHostedWhisperForSurah(surahNumber: Int) {
        viewModelScope.launch {
            val prefs = preferencesFlow.first()
            val endpoint = prefs.selfHostedWhisperUrl
            if (endpoint.isBlank()) {
                notifyMessage("Configure a free self-hosted Whisper HTTPS endpoint in Settings first.")
                return@launch
            }
            val audioUriStr = resolveAudioUri(surahNumber, surahAudioRecords.value, prefs)
            if (audioUriStr == null || !(audioUriStr.startsWith("content://") || audioUriStr.startsWith("file://"))) {
                notifyMessage("Import a local audio file for Surah $surahNumber first.")
                return@launch
            }
            _isBusy.value = true
            val res = SelfHostedWhisperClient.transcribeUrdu(app, endpoint, surahNumber, Uri.parse(audioUriStr))
            res.onSuccess { segs ->
                withContext(Dispatchers.IO) {
                    db.captionDao().clearForSurah(surahNumber)
                    db.captionDao().upsertAll(segs)
                }
                notifyMessage("Generated ${segs.size} Urdu captions via your Whisper server.")
            }.onFailure { err ->
                notifyMessage("Whisper error: ${err.localizedMessage ?: "Failed"}")
            }
            _isBusy.value = false
        }
    }

    fun importSubtitlesFromUri(surahNumber: Int, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val content = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                notifyMessage("Subtitle file was empty or unreadable.")
                return@launch
            }
            val dur = surahAudioRecords.value.firstOrNull { it.surahNumber == surahNumber }?.durationMs ?: 30_000L
            val segs = SubtitleParser.parseToSegments(surahNumber, content, dur)
            if (segs.isEmpty()) {
                notifyMessage("No valid Urdu caption lines found.")
                return@launch
            }
            db.captionDao().clearForSurah(surahNumber)
            db.captionDao().upsertAll(segs)
            notifyMessage("Imported ${segs.size} Urdu caption lines.")
        }
    }

    fun appendDictatedUrduCaption(urduPhrase: String) {
        val cleaned = urduPhrase.trim()
        if (cleaned.isEmpty()) return
        val surah = _selectedSurahForCaptions.value
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.captionDao().getBySurah(surah)
            val start = if (playbackState.value.currentSurahNumber == surah && playbackState.value.currentPositionMs > 0L) {
                playbackState.value.currentPositionMs
            } else {
                current.lastOrNull()?.endMs ?: 0L
            }
            db.captionDao().upsert(
                CaptionSegmentEntity(
                    surahNumber = surah,
                    orderIndex = current.size,
                    startMs = start,
                    endMs = start + 3500L,
                    urduText = cleaned,
                    source = "speech_recognizer"
                )
            )
            notifyMessage("Added Urdu caption at ${SubtitleParser.formatTimeMs(start)}.")
        }
    }

    fun addManualCaption(surahNumber: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.captionDao().getBySurah(surahNumber)
            val start = current.lastOrNull()?.endMs ?: 0L
            db.captionDao().upsert(
                CaptionSegmentEntity(
                    surahNumber = surahNumber,
                    orderIndex = current.size,
                    startMs = start,
                    endMs = start + 4000L,
                    urduText = "شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے",
                    source = "manual"
                )
            )
        }
    }

    fun updateCaption(segment: CaptionSegmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val safeEnd = segment.endMs.coerceAtLeast(segment.startMs + 400L)
            db.captionDao().upsert(segment.copy(endMs = safeEnd))
        }
    }

    fun deleteCaption(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.captionDao().deleteById(id)
        }
    }

    fun splitCaption(segment: CaptionSegmentEntity) {
        val words = segment.urduText.trim().split(Regex("\\s+"))
        if (words.size < 2) {
            notifyMessage("Caption needs at least two words to split.")
            return
        }
        val midWord = words.size / 2
        val firstText = words.take(midWord).joinToString(" ")
        val secondText = words.drop(midWord).joinToString(" ")
        val midTime = (segment.startMs + segment.endMs) / 2L
        viewModelScope.launch(Dispatchers.IO) {
            db.captionDao().upsert(segment.copy(endMs = midTime, urduText = firstText))
            db.captionDao().upsert(
                CaptionSegmentEntity(
                    surahNumber = segment.surahNumber,
                    orderIndex = segment.orderIndex + 1,
                    startMs = midTime,
                    endMs = segment.endMs.coerceAtLeast(midTime + 500L),
                    urduText = secondText,
                    source = segment.source
                )
            )
        }
    }

    fun updateCaptionStyle(style: CaptionStyleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.captionDao().upsertStyle(style)
        }
    }

    fun applyCaptionPreset(surahNumber: Int, preset: com.example.data.model.UrduCaptionStylePreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.captionDao().getStyle(surahNumber)
            val updated = CaptionStyleEntity.fromPreset(surahNumber, preset, existing)
            db.captionDao().upsertStyle(updated)
            notifyMessage("Applied caption style \"${preset.name}\".")
        }
    }

    fun applyCaptionStyleToAllSurahs(style: CaptionStyleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = (1..114).map { num ->
                val existing = db.captionDao().getStyle(num)
                style.copy(
                    surahNumber = num,
                    syncOffsetMs = existing?.syncOffsetMs ?: 0L,
                    positionFractionX = style.positionFractionX,
                    positionFractionY = style.positionFractionY
                )
            }
            db.captionDao().upsertAllStyles(all)
            notifyMessage("Applied Urdu caption colors & style to all 114 Surahs.")
        }
    }

    fun bakeCaptionSyncOffset(surahNumber: Int, offsetMs: Long) {
        if (offsetMs == 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            val list = db.captionDao().getBySurah(surahNumber)
            if (list.isEmpty()) return@launch
            val shifted = list.map { seg ->
                val newStart = (seg.startMs + offsetMs).coerceAtLeast(0L)
                val newEnd = (seg.endMs + offsetMs).coerceAtLeast(newStart + 400L)
                seg.copy(startMs = newStart, endMs = newEnd, source = "synced")
            }
            db.captionDao().clearForSurah(surahNumber)
            db.captionDao().upsertAll(shifted)
            val style = db.captionDao().getStyle(surahNumber)
            if (style != null) {
                db.captionDao().upsertStyle(style.copy(syncOffsetMs = 0L))
            }
            notifyMessage("Saved ${"%.1f".format(offsetMs / 1000f)}s voice sync into ${shifted.size} captions.")
        }
    }

    fun snapCaptionAndFollowingToVoice(segment: CaptionSegmentEntity) {
        val state = playbackState.value
        if (state.currentSurahNumber != segment.surahNumber || state.currentPositionMs <= 0L) {
            notifyMessage("Play Surah ${segment.surahNumber} audio first, then tap Sync Here when this line is spoken.")
            return
        }
        val targetStartMs = state.currentPositionMs
        viewModelScope.launch(Dispatchers.IO) {
            val style = db.captionDao().getStyle(segment.surahNumber)
            val currentOffset = style?.syncOffsetMs ?: 0L
            val delta = targetStartMs - (segment.startMs + currentOffset)
            val all = db.captionDao().getBySurah(segment.surahNumber)
            val targetIdx = all.indexOfFirst { it.id == segment.id }
            if (targetIdx < 0) return@launch

            val updated = all.mapIndexed { idx, seg ->
                if (idx >= targetIdx) {
                    val s = (seg.startMs + currentOffset + delta).coerceAtLeast(0L)
                    val e = (seg.endMs + currentOffset + delta).coerceAtLeast(s + 400L)
                    seg.copy(startMs = s, endMs = e, source = "synced")
                } else {
                    val s = (seg.startMs + currentOffset).coerceAtLeast(0L)
                    val e = (seg.endMs + currentOffset).coerceAtLeast(s + 400L)
                    seg.copy(startMs = s, endMs = e, source = "synced")
                }
            }
            db.captionDao().clearForSurah(segment.surahNumber)
            db.captionDao().upsertAll(updated)
            if (style != null && style.syncOffsetMs != 0L) {
                db.captionDao().upsertStyle(style.copy(syncOffsetMs = 0L))
            }
            notifyMessage("Locked line ${targetIdx + 1} & following lines to voice at ${SubtitleParser.formatTimeMs(targetStartMs)}.")
        }
    }

    fun mergeCaptions(first: CaptionSegmentEntity, second: CaptionSegmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val mergedText = "${first.urduText.trim()} ${second.urduText.trim()}".trim()
            val merged = first.copy(
                startMs = minOf(first.startMs, second.startMs),
                endMs = maxOf(first.endMs, second.endMs),
                urduText = mergedText
            )
            db.captionDao().upsert(merged)
            db.captionDao().deleteById(second.id)
            notifyMessage("Merged two Urdu caption segments.")
        }
    }

    // endregion

    // region Arabic Calligraphy Heading Styles

    fun applyHeadingPresetToSurah(surahNumber: Int, preset: CalligraphyStylePreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.headingStyleDao().getBySurah(surahNumber)
            val updated = SurahHeadingStyleEntity.fromPreset(surahNumber, preset, existing)
            db.headingStyleDao().upsert(updated)
            val fav = db.headingStyleDao().getFavoriteEntry(preset.id)
            db.headingStyleDao().upsertFavoriteEntry(
                FavoriteStyleEntity(
                    styleId = preset.id,
                    isFavorite = fav?.isFavorite ?: false,
                    lastUsedAtMs = System.currentTimeMillis()
                )
            )
            notifyMessage("Applied \"${preset.name}\" to Surah $surahNumber.")
        }
    }

    fun updateHeadingStyle(style: SurahHeadingStyleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.headingStyleDao().upsert(style)
        }
    }

    fun applyHeadingStyleToAllSurahs(style: SurahHeadingStyleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = (1..114).map { num -> style.copy(surahNumber = num) }
            db.headingStyleDao().upsertAll(all)
            notifyMessage("Applied this calligraphy style to all 114 Surahs.")
        }
    }

    fun resetHeadingStyle(surahNumber: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            db.headingStyleDao().deleteForSurah(surahNumber)
            notifyMessage("Reset Surah $surahNumber heading to classic Royal Gold default.")
        }
    }

    fun toggleFavoriteStyle(styleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.headingStyleDao().getFavoriteEntry(styleId)
            val nextFav = !(existing?.isFavorite ?: false)
            db.headingStyleDao().upsertFavoriteEntry(
                FavoriteStyleEntity(
                    styleId = styleId,
                    isFavorite = nextFav,
                    lastUsedAtMs = existing?.lastUsedAtMs ?: System.currentTimeMillis()
                )
            )
        }
    }

    fun saveCustomPalette(name: String, style: SurahHeadingStyleEntity) {
        val trimmed = name.trim().ifEmpty { "Custom Palette" }
        viewModelScope.launch(Dispatchers.IO) {
            db.headingStyleDao().insertPalette(
                SavedColorPaletteEntity(
                    name = trimmed,
                    colorMode = style.colorMode,
                    primaryArgb = style.primaryColorArgb,
                    secondaryArgb = style.secondaryColorArgb,
                    tertiaryArgb = style.tertiaryColorArgb,
                    outlineArgb = style.outlineColorArgb
                )
            )
            notifyMessage("Saved custom palette \"$trimmed\".")
        }
    }

    fun deleteCustomPalette(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.headingStyleDao().deletePalette(id)
        }
    }

    // endregion

    // region Background Library

    fun importBackgroundMedia(uri: Uri, isVideo: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val duration = if (isVideo) extractDurationMs(uri) else 0L
            val label = if (isVideo) "Imported Video" else "Imported Image"
            val title = "$label ${System.currentTimeMillis() % 1000}"
            db.importedBackgroundDao().insert(
                ImportedBackgroundEntity(
                    title = title,
                    uri = uri.toString(),
                    isVideo = isVideo,
                    durationMs = duration
                )
            )
            val asset = BackgroundAsset(
                id = "local_${System.currentTimeMillis()}",
                title = title,
                category = "My Device",
                type = if (isVideo) BackgroundType.LOCAL_VIDEO else BackgroundType.LOCAL_IMAGE,
                licenseNote = "User-imported personal media",
                localUri = uri.toString()
            )
            selectBackgroundForEditor(asset, duration)
            notifyMessage("Added $label to your library and selected it in Video Studio.")
        }
    }

    fun deleteImportedBackground(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.importedBackgroundDao().deleteById(id)
        }
    }

    fun selectBackgroundForEditor(asset: BackgroundAsset, videoDurationMs: Long = 30_000L) {
        val safeDur = if (videoDurationMs > 1000L) videoDurationMs else 30_000L
        _editorDraft.update {
            it.copy(
                selectedBackground = asset,
                trimStartMs = 0L,
                trimEndMs = safeDur,
                backgroundDurationMs = safeDur
            )
        }
    }

    // endregion

    // region Video Editor & Real MP4 Export

    fun updateEditorDraft(transform: (EditorDraftState) -> EditorDraftState) {
        _editorDraft.update(transform)
    }

    fun saveCurrentProject() {
        val draft = _editorDraft.value
        viewModelScope.launch(Dispatchers.IO) {
            db.projectDao().upsert(
                VideoProjectEntity(
                    title = draft.title,
                    surahNumber = draft.surahNumber,
                    backgroundId = draft.selectedBackground.id,
                    backgroundType = draft.selectedBackground.type.name,
                    backgroundLocalUri = draft.selectedBackground.localUri,
                    trimStartMs = draft.trimStartMs,
                    trimEndMs = draft.trimEndMs,
                    audioTrimStartMs = draft.audioTrimStartMs,
                    audioTrimEndMs = draft.audioTrimEndMs,
                    audioVolume = draft.audioVolume,
                    backgroundVolume = draft.backgroundVolume,
                    showCaptions = draft.showCaptions,
                    showHeading = draft.showHeading,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            notifyMessage("Project saved locally.")
        }
    }

    fun loadProjectIntoEditor(project: VideoProjectEntity) {
        selectSurahContext(project.surahNumber)
        val bg = LicensedBackgroundCatalog.byId(project.backgroundId)
            ?: BackgroundAsset(
                id = project.backgroundId,
                title = "Imported Media",
                category = "My Device",
                type = runCatching { BackgroundType.valueOf(project.backgroundType) }.getOrDefault(BackgroundType.BUNDLED_IMAGE),
                licenseNote = "Saved project media",
                localUri = project.backgroundLocalUri
            )
        _editorDraft.update {
            it.copy(
                surahNumber = project.surahNumber,
                title = project.title,
                selectedBackground = bg,
                trimStartMs = project.trimStartMs,
                trimEndMs = project.trimEndMs,
                audioTrimStartMs = project.audioTrimStartMs,
                audioTrimEndMs = project.audioTrimEndMs,
                audioVolume = project.audioVolume,
                backgroundVolume = project.backgroundVolume,
                showCaptions = project.showCaptions,
                showHeading = project.showHeading
            )
        }
    }

    fun startMp4Export() {
        val draft = _editorDraft.value
        viewModelScope.launch {
            val prefs = preferencesFlow.first()
            val records = surahAudioRecords.value
            val rawAudioUri = resolveAudioUri(draft.surahNumber, records, prefs)
            if (rawAudioUri == null) {
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = "Audio source unavailable for Surah ${draft.surahNumber}."
                    )
                }
                return@launch
            }
            // If audio is remote HTTPS, cache locally first so Media3 Transformer exports reliably with zero CDN stalls
            val effectiveAudioUriStr = if (rawAudioUri.startsWith("https://") || rawAudioUri.startsWith("http://")) {
                _exportState.value = ExportUiState(
                    isExporting = true,
                    progressPercent = 1,
                    statusText = "Downloading Urdu audio for reliable MP4 rendering..."
                )
                val cached = downloadStreamToLocalCache(draft.surahNumber, rawAudioUri)
                cached.getOrElse { err ->
                    _exportState.value = ExportUiState(
                        isExporting = false,
                        errorMessage = "Could not download audio for export: ${err.localizedMessage ?: "Network error"}"
                    )
                    return@launch
                }.let { Uri.fromFile(it).toString() }
            } else {
                rawAudioUri
            }
            val audioUriStr = effectiveAudioUriStr
            val captions = withContext(Dispatchers.IO) { db.captionDao().getBySurah(draft.surahNumber) }
            val style = withContext(Dispatchers.IO) {
                db.captionDao().getStyle(draft.surahNumber)
                    ?: CaptionStyleEntity(
                        surahNumber = draft.surahNumber,
                        fontId = prefs.defaultUrduFontId
                    )
            }
            val headingStyle = withContext(Dispatchers.IO) {
                db.headingStyleDao().getBySurah(draft.surahNumber)
                    ?: SurahHeadingStyleEntity.defaultFor(draft.surahNumber)
            }
            val knownDur = records.firstOrNull { it.surahNumber == draft.surahNumber }?.durationMs ?: 0L
            val catalogDur = ArchiveUrduAudioCatalog.durationMsFor(draft.surahNumber)
            val effectiveDur = when {
                knownDur > 1000L -> knownDur
                catalogDur > 1000L -> catalogDur
                captions.isNotEmpty() -> captions.maxOf { it.endMs }
                else -> 30_000L
            }

            _exportState.value = ExportUiState(
                isExporting = true,
                progressPercent = 2,
                statusText = "Preparing 9:16 video timeline, calligraphy & Nastaliq overlays..."
            )

            val res = exporter.exportMp4(
                request = ExportRequest(
                    title = draft.title,
                    surahNumber = draft.surahNumber,
                    audioUri = Uri.parse(audioUriStr),
                    audioDurationMs = effectiveDur,
                    background = draft.selectedBackground,
                    trimStartMs = draft.trimStartMs,
                    trimEndMs = draft.trimEndMs,
                    audioTrimStartMs = draft.audioTrimStartMs,
                    audioTrimEndMs = draft.audioTrimEndMs,
                    audioVolume = draft.audioVolume,
                    backgroundVolume = draft.backgroundVolume,
                    showCaptions = draft.showCaptions,
                    showHeading = draft.showHeading,
                    captions = captions,
                    captionStyle = style,
                    headingStyle = headingStyle,
                    is1080p = prefs.exportPreset == "1080p"
                ),
                onProgress = { pct ->
                    _exportState.update {
                        it.copy(
                            progressPercent = pct,
                            statusText = if (pct < 90) "Rendering H.264/AAC MP4 ($pct%)..." else "Finalizing container..."
                        )
                    }
                }
            )

            res.onSuccess { outcome ->
                val savedEntity = ExportedVideoEntity(
                    title = draft.title,
                    surahNumber = draft.surahNumber,
                    filePath = outcome.outputFile.absolutePath,
                    durationMs = outcome.durationMs,
                    fileSizeBytes = outcome.fileSizeBytes,
                    resolutionLabel = outcome.resolutionLabel
                )
                val newId = withContext(Dispatchers.IO) { db.exportedVideoDao().insert(savedEntity) }
                _exportState.value = ExportUiState(
                    isExporting = false,
                    progressPercent = 100,
                    statusText = "Export complete",
                    lastExportedFile = savedEntity.copy(id = newId)
                )
                notifyMessage("MP4 exported successfully (${outcome.resolutionLabel}).")
            }.onFailure { err ->
                _exportState.value = ExportUiState(
                    isExporting = false,
                    progressPercent = 0,
                    errorMessage = "Export failed: ${err.localizedMessage ?: "Unsupported codec or media source"}"
                )
            }
        }
    }

    fun cancelExport() {
        exporter.cancelExport()
        _exportState.value = ExportUiState(isExporting = false, progressPercent = 0)
        notifyMessage("Video export cancelled.")
    }

    fun dismissExportStatus() {
        _exportState.value = ExportUiState()
    }

    fun saveExportToGallery(video: ExportedVideoEntity) {
        viewModelScope.launch {
            val file = File(video.filePath)
            if (!file.exists()) {
                notifyMessage("Exported file no longer exists on device.")
                return@launch
            }
            val res = TarjumaVideoExporter.saveToGallery(app, file, video.title)
            res.onSuccess { uri ->
                withContext(Dispatchers.IO) {
                    db.exportedVideoDao().updateMediaStoreUri(video.id, uri.toString())
                }
                notifyMessage("Saved to Movies/Tarjuma Studio in your Gallery.")
            }.onFailure { err ->
                notifyMessage("Could not save to Gallery: ${err.localizedMessage}")
            }
        }
    }

    fun deleteExport(video: ExportedVideoEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(video.filePath).delete() }
            db.exportedVideoDao().deleteById(video.id)
            notifyMessage("Deleted exported video.")
        }
    }

    // endregion

    // region Settings

    fun setThemeMode(mode: String) = viewModelScope.launch { app.preferences.setThemeMode(mode) }
    fun setExportPreset(preset: String) = viewModelScope.launch { app.preferences.setExportPreset(preset) }
    fun setDefaultUrduFont(fontId: String) = viewModelScope.launch { app.preferences.setDefaultUrduFont(fontId) }
    fun saveAudioSourceSettings(url: String, offlinePermitted: Boolean) =
        viewModelScope.launch { app.preferences.setAuthorizedBaseAudioUrl(url, offlinePermitted) }
    fun saveWhisperUrl(url: String) = viewModelScope.launch { app.preferences.setSelfHostedWhisperUrl(url) }

    // endregion

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file") {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(app, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
