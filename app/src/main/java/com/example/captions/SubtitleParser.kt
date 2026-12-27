package com.example.captions

import com.example.data.local.CaptionSegmentEntity
import java.util.Locale

object SubtitleParser {

    fun parseToSegments(
        surahNumber: Int,
        rawText: String,
        fallbackDurationMs: Long = 30_000L
    ): List<CaptionSegmentEntity> {
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) return emptyList()

        // Try SRT / VTT cue parsing first
        val cueRegex = Regex(
            """(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})"""
        )
        val blocks = normalized.split(Regex("\n\\s*\n"))
        val parsed = mutableListOf<CaptionSegmentEntity>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeLineIndex = lines.indexOfFirst { cueRegex.containsMatchIn(it) }
            if (timeLineIndex >= 0) {
                val match = cueRegex.find(lines[timeLineIndex]) ?: continue
                val startMs = parseTimestampMs(
                    hours = match.groupValues[1].trimEnd(':').ifEmpty { "0" }.toLong(),
                    minutes = match.groupValues[2].toLong(),
                    seconds = match.groupValues[3].toLong(),
                    millis = match.groupValues[4].toLong()
                )
                val endMs = parseTimestampMs(
                    hours = match.groupValues[5].trimEnd(':').ifEmpty { "0" }.toLong(),
                    minutes = match.groupValues[6].toLong(),
                    seconds = match.groupValues[7].toLong(),
                    millis = match.groupValues[8].toLong()
                ).coerceAtLeast(startMs + 500L)
                val text = lines.drop(timeLineIndex + 1).joinToString(" ").trim()
                if (text.isNotEmpty()) {
                    parsed.add(
                        CaptionSegmentEntity(
                            surahNumber = surahNumber,
                            orderIndex = parsed.size,
                            startMs = startMs,
                            endMs = endMs,
                            urduText = text,
                            source = "srt_import"
                        )
                    )
                }
            }
        }
        if (parsed.isNotEmpty()) return parsed

        // Fallback: plain Urdu lines split evenly across fallbackDurationMs
        val plainLines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (plainLines.isEmpty()) return emptyList()
        val effectiveTotal = fallbackDurationMs.coerceAtLeast(plainLines.size * 2500L)
        val perLine = effectiveTotal / plainLines.size
        return plainLines.mapIndexed { idx, line ->
            CaptionSegmentEntity(
                surahNumber = surahNumber,
                orderIndex = idx,
                startMs = idx * perLine,
                endMs = if (idx == plainLines.lastIndex) effectiveTotal else (idx + 1) * perLine,
                urduText = line,
                source = "srt_import"
            )
        }
    }

    /**
     * Distributes authentic Urdu lines across detected VAD speech windows when counts match closely,
     * or proportionally weighted by character length across the full audio duration.
     */
    fun alignLinesToWindows(
        surahNumber: Int,
        urduLines: List<String>,
        totalDurationMs: Long,
        vadWindows: List<SpeechSegmentWindow>,
        source: String
    ): List<CaptionSegmentEntity> {
        if (urduLines.isEmpty()) return emptyList()

        // Split very long ayah translations into readable 9:16 lines (~58 chars max)
        val readableLines = urduLines.flatMap { splitLongUrduLine(it, maxChars = 64) }
        val duration = totalDurationMs.coerceAtLeast(readableLines.size * 3000L)

        if (vadWindows.size == readableLines.size) {
            return readableLines.mapIndexed { index, text ->
                CaptionSegmentEntity(
                    surahNumber = surahNumber,
                    orderIndex = index,
                    startMs = vadWindows[index].startMs,
                    endMs = vadWindows[index].endMs.coerceAtLeast(vadWindows[index].startMs + 800L),
                    urduText = text,
                    source = "vad_aligned"
                )
            }
        }

        // Character- and punctuation-weighted alignment with realistic intro silence lead-in
        // (Shamshad Ali Khan recordings begin with Surah announcement / Bismillah pause before Ayah 1)
        val hasVad = vadWindows.isNotEmpty()
        val defaultIntroLeadMs = when {
            duration >= 60_000L -> 5_000L
            duration >= 25_000L -> 3_800L
            duration >= 12_000L -> 2_200L
            else -> 900L
        }
        val defaultTailMs = (duration * 0.03f).toLong().coerceIn(500L, 2_500L)
        val spanStart = if (hasVad) {
            vadWindows.first().startMs
        } else {
            defaultIntroLeadMs
        }
        val spanEnd = if (hasVad) {
            vadWindows.last().endMs.coerceAtLeast(spanStart + 3000L)
        } else {
            (duration - defaultTailMs).coerceAtLeast(spanStart + readableLines.size * 1200L)
        }
        val totalSpan = (spanEnd - spanStart).coerceAtLeast(readableLines.size * 1500L)
        val weights = readableLines.map { weightedSpeechUnits(it) }
        val totalWeight = weights.sum().coerceAtLeast(1.0)

        var cursorMs = spanStart.toDouble()
        return readableLines.mapIndexed { index, text ->
            val weight = weights[index] / totalWeight
            val segDur = (totalSpan * weight).coerceAtLeast(1000.0)
            val start = cursorMs.toLong()
            val end = if (index == readableLines.lastIndex) spanEnd else (cursorMs + segDur).toLong()
            cursorMs += segDur
            CaptionSegmentEntity(
                surahNumber = surahNumber,
                orderIndex = index,
                startMs = start,
                endMs = end.coerceAtLeast(start + 700L),
                urduText = text,
                source = source
            )
        }
    }

    /**
     * Estimates relative spoken duration in Urdu using character count plus natural pause weights
     * for commas, full stops, question marks, and semicolons.
     */
    private fun weightedSpeechUnits(line: String): Double {
        val base = line.length.coerceAtLeast(6).toDouble()
        val pauseCount = line.count { it == '،' || it == '۔' || it == '؟' || it == '؛' || it == ',' || it == '.' || it == ':' }
        return base + pauseCount * 6.5
    }

    fun splitLongUrduLine(text: String, maxChars: Int = 64): List<String> {
        val trimmed = text.trim()
        if (trimmed.length <= maxChars) return listOf(trimmed)
        val words = trimmed.split(Regex("\\s+"))
        val result = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            if (current.isNotEmpty() && current.length + word.length + 1 > maxChars) {
                result.add(current.toString().trim())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }
        if (current.isNotEmpty()) result.add(current.toString().trim())
        return result
    }

    fun formatTimeMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val minutes = (safe / 60_000L)
        val seconds = (safe % 60_000L) / 1000L
        val tenths = (safe % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }

    fun formatDurationSimple(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSec = safe / 1000L
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Resolves the exact Urdu caption line for the live audio playback timestamp.
     * [syncOffsetMs]: positive values delay text so it waits for the voice; negative values show text earlier.
     */
    fun findActiveCaption(
        captions: List<CaptionSegmentEntity>,
        positionMs: Long,
        actualDurationMs: Long = 0L,
        syncOffsetMs: Long = 0L,
        showFallbackBeforeStart: Boolean = true
    ): CaptionSegmentEntity? {
        if (captions.isEmpty()) return null
        val adjustedPos = positionMs - syncOffsetMs
        val firstStart = captions.minOfOrNull { it.startMs } ?: 0L

        // If captions are still waiting for the voice / intro pause, keep screen clear when playback is active
        if (adjustedPos < firstStart) {
            return if (showFallbackBeforeStart) captions.firstOrNull() else null
        }

        val safePos = adjustedPos.coerceAtLeast(0L)

        // When captions were proportionally estimated from a catalog duration and real MP3 duration differs,
        // scale proportionally between firstStart and spanEnd so drift never builds up.
        val spanEnd = captions.maxOfOrNull { it.endMs } ?: 0L
        if (actualDurationMs > 4000L && spanEnd > 4000L && captions.all { it.source == "jalandhry_api" }) {
            val durDiff = kotlin.math.abs(actualDurationMs - spanEnd)
            if (durDiff > 3500L) {
                val effectiveEnd = (actualDurationMs - 1500L).coerceAtLeast(firstStart + 2000L)
                val progress = ((safePos - firstStart).toDouble() / (effectiveEnd - firstStart).toDouble()).coerceIn(0.0, 1.0)
                val mappedPos = (firstStart + progress * (spanEnd - firstStart)).toLong()
                captions.firstOrNull { mappedPos in it.startMs..it.endMs }?.let { return it }
            }
        }

        // Direct timestamp match
        captions.firstOrNull { safePos in it.startMs..it.endMs }?.let { return it }

        // Between short silent gaps, hold nearest preceding spoken line
        return captions.lastOrNull { it.startMs <= safePos }
    }

    private fun parseTimestampMs(hours: Long, minutes: Long, seconds: Long, millis: Long): Long =
        ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L + millis
}
