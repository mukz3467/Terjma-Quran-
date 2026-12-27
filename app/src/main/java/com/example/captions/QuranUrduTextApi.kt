package com.example.captions

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches verified, public Maulana Fateh Muhammad Jalandhari Urdu translation script
 * in proper Urdu Nastaliq script (never Roman Urdu) from AlQuran.cloud (free, no API key).
 * Uses org.json directly to avoid reflection/codegen edge cases across Android builds.
 */
object QuranUrduTextApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchJalandhariUrduAyahs(surahNumber: Int): Result<List<String>> =
        withContext(Dispatchers.IO) {
            try {
                val safeSurah = surahNumber.coerceIn(1, 114)
                val url = "https://api.alquran.cloud/v1/surah/$safeSurah/ur.jalandhry"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "TarjumaStudio/1.0 (Android)")
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Urdu caption service returned HTTP ${response.code}")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext Result.failure(
                            IllegalStateException("Empty response from Urdu caption service.")
                        )
                    }
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data")
                        ?: return@withContext Result.failure(
                            IllegalStateException("Malformed caption payload for Surah $safeSurah.")
                        )
                    val ayahs = data.optJSONArray("ayahs")
                        ?: return@withContext Result.failure(
                            IllegalStateException("No ayahs returned for Surah $safeSurah.")
                        )
                    val lines = ArrayList<String>(ayahs.length())
                    for (i in 0 until ayahs.length()) {
                        val obj = ayahs.optJSONObject(i) ?: continue
                        val text = obj.optString("text", "").trim()
                        if (text.isNotEmpty()) {
                            lines.add(text)
                        }
                    }
                    if (lines.isEmpty()) {
                        Result.failure(IllegalStateException("No Urdu lines returned for Surah $safeSurah."))
                    } else {
                        Result.success(lines)
                    }
                }
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
}
