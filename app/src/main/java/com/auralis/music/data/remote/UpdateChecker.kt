package com.auralis.music.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val isUpdateAvailable: Boolean,
    val releaseNotes: String,
    val htmlUrl: String
)

class UpdateChecker(
    private val httpGet: suspend (url: String) -> Pair<Int, String> = ::defaultHttpsGet
) {

    companion object {
        private const val TIMEOUT_MS = 8_000
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        fun isValidRepoSlug(slug: String): Boolean = REPO_SLUG_REGEX.matches(slug.trim())

        /**
         * Compares two SemVer strings (e.g. "v1.2.0" vs "1.0.5").
         * Returns > 0 if candidate > current, 0 if equal, < 0 if candidate < current.
         */
        fun compareSemVer(candidate: String, current: String): Int {
            val a = parseParts(candidate)
            val b = parseParts(current)
            val len = maxOf(a.size, b.size)
            for (i in 0 until len) {
                val ai = a.getOrElse(i) { 0 }
                val bi = b.getOrElse(i) { 0 }
                if (ai != bi) return ai.compareTo(bi)
            }
            return 0
        }

        private fun parseParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
                .substringBefore("-")
                .substringBefore("+")
            return cleaned.split(".").map { it.toIntOrNull() ?: 0 }
        }

        private suspend fun defaultHttpsGet(url: String): Pair<Int, String> =
            withContext(Dispatchers.IO) {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Auralis-Android")
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
                    code to body
                } finally {
                    conn.disconnect()
                }
            }
    }

    suspend fun checkLatestRelease(repoSlug: String, currentVersion: String): Result<ReleaseUpdateInfo> {
        val trimmed = repoSlug.trim()
        if (!isValidRepoSlug(trimmed)) {
            return Result.failure(IllegalArgumentException("GitHub repository slug not configured (expected owner/repo)."))
        }
        return try {
            val (code, body) = httpGet("https://api.github.com/repos/$trimmed/releases/latest")
            if (code == 404) {
                return Result.failure(IllegalStateException("No published GitHub releases found for $trimmed."))
            }
            if (code !in 200..299) {
                return Result.failure(IllegalStateException("GitHub Releases API returned HTTP $code."))
            }
            val obj = JSONObject(body)
            val tagName = obj.optString("tag_name").ifBlank { obj.optString("name") }
            val htmlUrl = obj.optString("html_url")
            val notes = obj.optString("body", "").take(600)
            if (tagName.isBlank() || !htmlUrl.startsWith("https://")) {
                return Result.failure(IllegalStateException("Invalid release metadata from GitHub."))
            }
            Result.success(
                ReleaseUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = tagName,
                    isUpdateAvailable = compareSemVer(tagName, currentVersion) > 0,
                    releaseNotes = notes.ifBlank { "No release notes provided." },
                    htmlUrl = htmlUrl
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
