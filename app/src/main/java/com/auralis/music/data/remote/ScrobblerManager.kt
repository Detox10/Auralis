package com.auralis.music.data.remote

import android.content.Context
import android.util.Log
import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Dispatches scrobbles and presence updates over HTTPS with strict failure isolation.
 * Never logs credentials, tokens, or authorization headers.
 */
class ScrobblerManager(context: Context) {

    companion object {
        const val TOGGLE_LISTENBRAINZ = "enabled_listenbrainz"
        const val TOGGLE_LASTFM = "enabled_lastfm"
        const val TOGGLE_DISCORD = "enabled_discord"
        private const val TIMEOUT_MS = 5000
    }

    val credentialStore = SecureCredentialStore(context)

    suspend fun scrobble(song: Song): Result<Unit> = withContext(Dispatchers.IO) {
        var anyFailure: Throwable? = null

        if (credentialStore.isEnabled(TOGGLE_LISTENBRAINZ)) {
            val token = credentialStore.getSecret(SecureCredentialStore.KEY_LISTENBRAINZ_TOKEN)
            if (token.isNotBlank()) {
                val res = submitListenBrainz(song, token)
                if (res.isFailure) anyFailure = res.exceptionOrNull()
            }
        }

        if (credentialStore.isEnabled(TOGGLE_LASTFM)) {
            val apiKey = credentialStore.getSecret(SecureCredentialStore.KEY_LASTFM_API_KEY)
            val apiSecret = credentialStore.getSecret(SecureCredentialStore.KEY_LASTFM_API_SECRET)
            val sessionKey = credentialStore.getSecret(SecureCredentialStore.KEY_LASTFM_SESSION_KEY)
            if (apiKey.isNotBlank() && apiSecret.isNotBlank() && sessionKey.isNotBlank()) {
                val res = submitLastFmScrobble(song, apiKey, apiSecret, sessionKey)
                if (res.isFailure) anyFailure = res.exceptionOrNull()
            }
        }

        if (credentialStore.isEnabled(TOGGLE_DISCORD)) {
            val webhook = credentialStore.getSecret(SecureCredentialStore.KEY_DISCORD_WEBHOOK_URL)
            if (webhook.startsWith("https://")) {
                val res = postDiscordPresence(song, webhook)
                if (res.isFailure) anyFailure = res.exceptionOrNull()
            }
        }

        if (anyFailure != null) Result.failure(anyFailure) else Result.success(Unit)
    }

    private fun submitListenBrainz(song: Song, token: String): Result<Unit> {
        return try {
            val payload = JSONObject().apply {
                put("listen_type", "single")
                put("payload", JSONArray().apply {
                    put(JSONObject().apply {
                        put("listened_at", System.currentTimeMillis() / 1000L)
                        put("track_metadata", JSONObject().apply {
                            put("artist_name", song.artist)
                            put("track_name", song.title)
                            if (song.album.isNotBlank()) put("release_name", song.album)
                        })
                    })
                })
            }.toString()

            val conn = (URL("https://api.listenbrainz.org/1/submit-listens").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Token $token")
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success(Unit) else Result.failure(Exception("ListenBrainz HTTP $code"))
        } catch (e: Exception) {
            Log.w("AURALIS_SCROBBLE", "ListenBrainz scrobble isolated failure: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    private fun submitLastFmScrobble(
        song: Song,
        apiKey: String,
        apiSecret: String,
        sessionKey: String
    ): Result<Unit> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000L).toString()
            val params = mutableMapOf(
                "method" to "track.scrobble",
                "artist" to song.artist,
                "track" to song.title,
                "timestamp" to timestamp,
                "api_key" to apiKey,
                "sk" to sessionKey
            )
            if (song.album.isNotBlank()) {
                params["album"] = song.album
            }
            val apiSig = ScrobblePolicy.computeLastFmApiSig(params, apiSecret)
            params["api_sig"] = apiSig
            params["format"] = "json"

            val body = params.entries.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            }

            val conn = (URL("https://ws.audioscrobbler.com/2.0/").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success(Unit) else Result.failure(Exception("Last.fm HTTP $code"))
        } catch (e: Exception) {
            Log.w("AURALIS_SCROBBLE", "Last.fm scrobble isolated failure: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    private fun postDiscordPresence(song: Song, webhookUrl: String): Result<Unit> {
        return try {
            val payload = JSONObject().apply {
                put("content", "Now Playing on Auralis: **${song.title}** — ${song.artist}")
            }.toString()
            val conn = (URL(webhookUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success(Unit) else Result.failure(Exception("Discord HTTP $code"))
        } catch (e: Exception) {
            Log.w("AURALIS_SCROBBLE", "Discord presence isolated failure: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }
}
