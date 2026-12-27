package com.example.captions

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class SpeechSegmentWindow(
    val startMs: Long,
    val endMs: Long
)

/**
 * Lightweight, memory-safe Voice Activity Detection (VAD) segmenter using MediaExtractor + MediaCodec.
 * Streams decoded PCM chunks without loading the whole audio file into RAM (safe for 4GB RAM devices).
 * Detects real spoken phrases and silence boundaries inside imported Shamshad Ali Khan Urdu recordings.
 */
object AudioVadSegmenter {

    suspend fun detectSpeechWindows(
        context: Context,
        audioUri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<Pair<Long, List<SpeechSegmentWindow>>> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (audioUri.scheme == "file") {
                extractor.setDataSource(audioUri.path ?: "")
            } else {
                extractor.setDataSource(context, audioUri, null)
            }

            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) {
                return@withContext Result.failure(IllegalArgumentException("No audio track found in file."))
            }

            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            val durationMs = durationUs / 1000L

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            // Track RMS energy per 100ms frame window
            val frameDurationMs = 100L
            val frameEnergies = mutableListOf<Double>()
            var energySumSq = 0.0
            var sampleCountInFrame = 0
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1
            val samplesPerFrame = ((sampleRate * channelCount) * frameDurationMs / 1000L).toInt().coerceAtLeast(1)

            // Cap full scan at 15 minutes for responsiveness on low-RAM phones
            val maxScanUs = 15L * 60L * 1_000_000L
            var lastProgressEmit = 0L

            while (!outputDone) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(5000)
                    if (inIndex >= 0) {
                        val inBuffer: ByteBuffer? = codec.getInputBuffer(inIndex)
                        val sampleSize = if (inBuffer != null) extractor.readSampleData(inBuffer, 0) else -1
                        val sampleTimeUs = extractor.sampleTime
                        if (sampleSize < 0 || sampleTimeUs > maxScanUs) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, sampleSize, sampleTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 5000)
                if (outIndex >= 0) {
                    if (bufferInfo.size > 0) {
                        val outBuffer = codec.getOutputBuffer(outIndex)
                        if (outBuffer != null) {
                            outBuffer.position(bufferInfo.offset)
                            outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            while (shortBuf.hasRemaining()) {
                                val s = shortBuf.get().toDouble() / 32768.0
                                energySumSq += s * s
                                sampleCountInFrame++
                                if (sampleCountInFrame >= samplesPerFrame) {
                                    frameEnergies.add(sqrt(energySumSq / sampleCountInFrame))
                                    energySumSq = 0.0
                                    sampleCountInFrame = 0
                                }
                            }
                        }
                    }
                    val nowUs = bufferInfo.presentationTimeUs
                    if (durationUs > 0 && nowUs - lastProgressEmit > 250_000L) {
                        lastProgressEmit = nowUs
                        onProgress((nowUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f))
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            if (sampleCountInFrame > 0) {
                frameEnergies.add(sqrt(energySumSq / sampleCountInFrame))
            }

            if (frameEnergies.isEmpty()) {
                return@withContext Result.success(durationMs to emptyList())
            }

            val sorted = frameEnergies.sorted()
            val noiseFloor = sorted[(sorted.size * 0.15).toInt().coerceIn(0, sorted.lastIndex)]
            val peakRef = sorted[(sorted.size * 0.90).toInt().coerceIn(0, sorted.lastIndex)]
            val threshold = (noiseFloor + (peakRef - noiseFloor) * 0.18).coerceAtLeast(0.015)

            val windows = mutableListOf<SpeechSegmentWindow>()
            var inSpeech = false
            var segStartFrame = 0
            var silenceRun = 0
            val minSilenceFrames = 4 // 400ms pause separates spoken clauses
            val minSpeechFrames = 6  // 600ms minimum phrase

            for (i in frameEnergies.indices) {
                val loud = frameEnergies[i] >= threshold
                if (loud) {
                    if (!inSpeech) {
                        inSpeech = true
                        segStartFrame = i
                    }
                    silenceRun = 0
                } else if (inSpeech) {
                    silenceRun++
                    if (silenceRun >= minSilenceFrames) {
                        val endFrame = (i - silenceRun + 1).coerceAtLeast(segStartFrame + 1)
                        if (endFrame - segStartFrame >= minSpeechFrames) {
                            windows.add(
                                SpeechSegmentWindow(
                                    startMs = segStartFrame * frameDurationMs,
                                    endMs = endFrame * frameDurationMs
                                )
                            )
                        }
                        inSpeech = false
                        silenceRun = 0
                    }
                }
            }
            if (inSpeech) {
                val endFrame = frameEnergies.size
                if (endFrame - segStartFrame >= minSpeechFrames) {
                    windows.add(
                        SpeechSegmentWindow(
                            startMs = segStartFrame * frameDurationMs,
                            endMs = endFrame * frameDurationMs
                        )
                    )
                }
            }

            val finalDurationMs = if (durationMs > 0) durationMs else frameEnergies.size * frameDurationMs
            onProgress(1f)
            Result.success(finalDurationMs to windows)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
