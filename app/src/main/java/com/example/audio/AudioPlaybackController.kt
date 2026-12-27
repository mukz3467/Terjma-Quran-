package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.data.model.QuranSurahCatalog
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val currentSurahNumber: Int = 1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val hasActiveMedia: Boolean = false,
    val isStreaming: Boolean = false,
    val errorMessage: String? = null
)

class AudioPlaybackController(
    private val context: Context,
    private val onPositionPersist: (surahNumber: Int, positionMs: Long, durationMs: Long) -> Unit,
    private val onPlaybackError: (String) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var lastPersistMs = 0L

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context.applicationContext,
            ComponentName(context.applicationContext, TarjumaAudioService::class.java)
        )
        val future = MediaController.Builder(context.applicationContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(playerListener)
                        syncFromPlayer(mediaController)
                    }
                    .onFailure { err ->
                        controllerFuture = null
                        val msg = "Audio service unavailable: ${err.localizedMessage ?: "Retry"}"
                        _state.update { it.copy(isBuffering = false, errorMessage = msg) }
                        onPlaybackError(msg)
                    }
            },
            MoreExecutors.directExecutor()
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, isBuffering = if (isPlaying) false else it.isBuffering) }
            if (isPlaying) startProgressLoop() else {
                stopProgressLoop()
                persistNow()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = (controller?.duration ?: 0L).coerceAtLeast(0L)
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (dur > 0) dur else it.durationMs,
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
            if (playbackState == Player.STATE_READY) {
                startProgressLoop()
            } else if (playbackState == Player.STATE_ENDED) {
                stopProgressLoop()
                persistNow()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val detail = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "Network error while streaming Surah ${_state.value.currentSurahNumber}. Check your internet connection."
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                    "Stream server returned an error for Surah ${_state.value.currentSurahNumber}. Please try again or import a local MP3."
                else -> "Playback error: ${error.localizedMessage ?: error.errorCodeName}"
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = detail
                )
            }
            onPlaybackError(detail)
        }
    }

    private fun syncFromPlayer(player: Player) {
        val dur = player.duration.coerceAtLeast(0L)
        _state.update {
            it.copy(
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = if (dur > 0) dur else it.durationMs,
                hasActiveMedia = player.mediaItemCount > 0
            )
        }
        if (player.isPlaying) startProgressLoop()
    }

    fun playSurah(
        surahNumber: Int,
        audioUri: String,
        resumePositionMs: Long = 0L,
        expectedDurationMs: Long = 0L,
        speed: Float = _state.value.playbackSpeed
    ) {
        val mediaController = controller
        val surah = QuranSurahCatalog.byNumber(surahNumber)
        val fallbackDur = if (expectedDurationMs > 0L) expectedDurationMs else ArchiveUrduAudioCatalog.durationMsFor(surahNumber)
        val streaming = audioUri.startsWith("https://") || audioUri.startsWith("http://")

        _state.update {
            it.copy(
                currentSurahNumber = surahNumber,
                errorMessage = null,
                hasActiveMedia = true,
                isBuffering = true,
                isStreaming = streaming,
                durationMs = fallbackDur,
                currentPositionMs = resumePositionMs.coerceAtLeast(0L),
                playbackSpeed = speed
            )
        }
        if (mediaController == null) {
            connect()
            scope.launch {
                repeat(30) {
                    delay(120)
                    controller?.let { ready ->
                        loadAndPlay(ready, surahNumber, surah.englishName, surah.urduName, audioUri, resumePositionMs, speed)
                        return@launch
                    }
                }
                val msg = "Audio service is still starting — please tap Play again."
                _state.update { it.copy(isBuffering = false, errorMessage = msg) }
                onPlaybackError(msg)
            }
            return
        }
        loadAndPlay(mediaController, surahNumber, surah.englishName, surah.urduName, audioUri, resumePositionMs, speed)
    }

    private fun loadAndPlay(
        mediaController: MediaController,
        surahNumber: Int,
        englishName: String,
        urduName: String,
        audioUri: String,
        resumePositionMs: Long,
        speed: Float
    ) {
        val metadata = MediaMetadata.Builder()
            .setTitle("$surahNumber. $englishName ($urduName)")
            .setArtist(QuranSurahCatalog.NARRATOR_NAME)
            .setAlbumTitle("Quran Urdu Translation — ${QuranSurahCatalog.TRANSLATION_AUTHOR}")
            .build()

        val item = MediaItem.Builder()
            .setMediaId("surah_$surahNumber")
            .setUri(Uri.parse(audioUri))
            .setMediaMetadata(metadata)
            .build()

        val safeResume = if (resumePositionMs > 1000L && resumePositionMs < _state.value.durationMs - 2000L) {
            resumePositionMs
        } else 0L

        mediaController.setMediaItem(item, safeResume)
        mediaController.playbackParameters = PlaybackParameters(speed)
        mediaController.prepare()
        mediaController.play()
        _state.update { it.copy(isBuffering = true, currentSurahNumber = surahNumber, hasActiveMedia = true) }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else if (player.mediaItemCount > 0) {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped) }
        persistNow()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun pause() {
        controller?.pause()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = controller
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = if (dur > 0) dur else it.durationMs,
                            isPlaying = player.isPlaying,
                            isBuffering = player.playbackState == Player.STATE_BUFFERING
                        )
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastPersistMs > 4000L) {
                        lastPersistMs = now
                        onPositionPersist(_state.value.currentSurahNumber, pos, dur)
                    }
                }
                delay(90)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistNow() {
        val current = _state.value
        if (current.hasActiveMedia) {
            onPositionPersist(current.currentSurahNumber, current.currentPositionMs, current.durationMs)
        }
    }

    fun release() {
        stopProgressLoop()
        persistNow()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
