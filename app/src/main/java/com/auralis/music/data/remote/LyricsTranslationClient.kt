package com.auralis.music.data.remote

import com.auralis.music.data.model.LyricLine
import com.auralis.music.data.model.Lyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * HTTPS-only lyrics translator preserving [mm:ss.xx] timestamps line-by-line
 * with an in-memory LRU cache so scrolling/replaying never re-fetches.
 * Supports MyMemory (zero-config default) and optional self-hosted LibreTranslate HTTPS endpoints.
 */
class LyricsTranslationClient(
    private val httpGet: suspend (url: String) -> Pair<Int, String> = ::defaultHttpsGet,
    private val httpPostJson: suspend (url: String, jsonBody: String) -> Pair<Int, String> = ::defaultHttpsPostJson
) {

    companion object {
        private const val MYMEMORY_URL = "https://api.mymemory.translated.net/get"
        private const val TIMEOUT_MS = 8_000
        private const val MAX_CACHE_ENTRIES = 32

        val SUPPORTED_LANGUAGES = listOf(
            "en" to "English",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "hi" to "Hindi",
            "ja" to "Japanese",
            "ko" to "Korean",
            "pt" to "Portuguese"
        )

        private suspend fun defaultHttpsGet(url: String): Pair<Int, String> =
            withContext(Dispatchers.IO) {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    code to (stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "")
                } finally {
                    conn.disconnect()
                }
            }

        private suspend fun defaultHttpsPostJson(url: String, jsonBody: String): Pair<Int, String> =
            withContext(Dispatchers.IO) {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                try {
                    conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    code to (stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "")
                } finally {
                    conn.disconnect()
                }
            }
    }

    private val cache = object : LinkedHashMap<String, List<LyricLine>>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<LyricLine>>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    suspend fun translateLyrics(
        trackKey: String,
        lyrics: Lyrics,
        targetLang: String,
        libreTranslateEndpoint: String = "",
        apiKey: String = ""
    ): Result<List<LyricLine>> {
        if (lyrics.lines.isEmpty()) {
            return Result.success(emptyList())
        }
        val cacheKey = "${trackKey}__${targetLang.lowercase()}__${libreTranslateEndpoint.trim()}"
        synchronized(cache) {
            cache[cacheKey]?.let { return Result.success(it) }
        }

        val translatedLines = mutableListOf<LyricLine>()
        val useLibre = libreTranslateEndpoint.trim().startsWith("https://")

        try {
            if (useLibre) {
                val endpoint = libreTranslateEndpoint.trim().trimEnd('/') + "/translate"
                for (line in lyrics.lines) {
                    if (line.text.isBlank()) {
                        translatedLines.add(line)
                        continue
                    }
                    val payload = JSONObject().apply {
                        put("q", line.text)
                        put("source", "auto")
                        put("target", targetLang)
                        put("format", "text")
                        if (apiKey.isNotBlank()) put("api_key", apiKey)
                    }.toString()
                    val (code, body) = httpPostJson(endpoint, payload)
                    if (code !in 200..299) {
                        return Result.failure(IllegalStateException("LibreTranslate HTTP $code"))
                    }
                    val translated = JSONObject(body).optString("translatedText", line.text)
                    translatedLines.add(LyricLine(timeMs = line.timeMs, text = translated))
                }
            } else {
                // Batch non-blank lines with newline separator to avoid hitting MyMemory per-line rate limits
                val nonBlankIndices = lyrics.lines.indices.filter { lyrics.lines[it].text.isNotBlank() }
                val joined = nonBlankIndices.joinToString("\n") { lyrics.lines[it].text }
                val encodedQ = URLEncoder.encode(joined, "UTF-8")
                val url = "$MYMEMORY_URL?q=$encodedQ&langpair=${URLEncoder.encode("autodetect|$targetLang", "UTF-8")}"
                val (code, body) = httpGet(url)
                if (code !in 200..299) {
                    return Result.failure(IllegalStateException("Translation service unavailable (HTTP $code)"))
                }
                val root = JSONObject(body)
                val responseStatus = root.optInt("responseStatus", 200)
                if (responseStatus != 200) {
                    return Result.failure(IllegalStateException("Translation rate limited (status $responseStatus)"))
                }
                val translatedBlob = root.optJSONObject("responseData")?.optString("translatedText", "") ?: ""
                val splitLines = translatedBlob.split("\n")

                var ptr = 0
                for (i in lyrics.lines.indices) {
                    val orig = lyrics.lines[i]
                    if (orig.text.isBlank()) {
                        translatedLines.add(orig)
                    } else {
                        val translatedText = splitLines.getOrNull(ptr)?.trim()?.ifBlank { orig.text } ?: orig.text
                        ptr++
                        translatedLines.add(LyricLine(timeMs = orig.timeMs, text = translatedText))
                    }
                }
            }

            synchronized(cache) {
                cache[cacheKey] = translatedLines
            }
            return Result.success(translatedLines)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
