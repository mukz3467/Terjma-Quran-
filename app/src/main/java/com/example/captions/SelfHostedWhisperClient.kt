package com.example.captions

import android.content.Context
import android.net.Uri
import com.example.data.local.CaptionSegmentEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class WhisperSegmentDto(
    val start: Double,
    val end: Double,
    val text: String
)

@JsonClass(generateAdapter = true)
data class WhisperResponseDto(
    val text: String? = null,
    val segments: List<WhisperSegmentDto> = emptyList()
)

/**
 * Optional free self-hosted Whisper / whisper.cpp / faster-whisper server client.
 * Disabled by default. Never calls paid APIs and requires no hardcoded keys.
 * Expected endpoint response: OpenAI/Whisper-compatible verbose JSON with `segments[{start, end, text}]`.
 */
object SelfHostedWhisperClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(WhisperResponseDto::class.java)

    suspend fun transcribeUrdu(
        context: Context,
        serverEndpointUrl: String,
        surahNumber: Int,
        audioUri: Uri
    ): Result<List<CaptionSegmentEntity>> = withContext(Dispatchers.IO) {
        if (serverEndpointUrl.isBlank() || !serverEndpointUrl.startsWith("https://")) {
            return@withContext Result.failure(
                IllegalArgumentException("Configure an HTTPS self-hosted Whisper endpoint URL in Settings first.")
            )
        }
        try {
            val bytes = context.contentResolver.openInputStream(audioUri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Unable to read audio file."))

            // Safety limit for 4GB RAM devices (25MB max upload chunk)
            if (bytes.size > 25 * 1024 * 1024) {
                return@withContext Result.failure(
                    IllegalArgumentException("Audio exceeds 25 MB limit for single-shot self-hosted transcription. Trim or split the recording first.")
                )
            }

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("language", "ur")
                .addFormDataPart("task", "transcribe")
                .addFormDataPart("response_format", "verbose_json")
                .addFormDataPart(
                    "file",
                    "surah_${surahNumber}.mp3",
                    bytes.toRequestBody("audio/mpeg".toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url(serverEndpointUrl)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Whisper server returned HTTP ${response.code}")
                    )
                }
                val raw = response.body?.string().orEmpty()
                val dto = adapter.fromJson(raw)
                val segs = dto?.segments.orEmpty()
                    .filter { it.text.isNotBlank() }
                    .mapIndexed { idx, s ->
                        CaptionSegmentEntity(
                            surahNumber = surahNumber,
                            orderIndex = idx,
                            startMs = (s.start * 1000.0).toLong().coerceAtLeast(0L),
                            endMs = (s.end * 1000.0).toLong().coerceAtLeast((s.start * 1000.0).toLong() + 500L),
                            urduText = s.text.trim(),
                            source = "whisper_self_hosted"
                        )
                    }
                if (segs.isNotEmpty()) {
                    Result.success(segs)
                } else if (!dto?.text.isNullOrBlank()) {
                    Result.success(SubtitleParser.parseToSegments(surahNumber, dto!!.text!!))
                } else {
                    Result.failure(IllegalStateException("Server returned no Urdu caption segments."))
                }
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
