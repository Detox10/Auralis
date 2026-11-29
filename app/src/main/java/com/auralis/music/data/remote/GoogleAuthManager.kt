package com.auralis.music.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.auralis.music.BuildConfig
import com.auralis.music.data.local.SecureCredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

/**
 * Pure Kotlin OAuth token expiry & refresh decision policy for JVM unit testing.
 */
object TokenExpiryPolicy {
    const val REFRESH_BUFFER_MS = 60_000L

    fun isTokenExpiringSoon(
        expiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        bufferMs: Long = REFRESH_BUFFER_MS
    ): Boolean {
        if (expiresAtMs <= 0L) return true
        return nowMs >= (expiresAtMs - bufferMs)
    }

    fun shouldRefreshToken(
        accessToken: String,
        refreshToken: String,
        expiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (refreshToken.isBlank()) return false
        if (accessToken.isBlank()) return true
        return isTokenExpiringSoon(expiresAtMs, nowMs)
    }
}

data class GoogleAccountStatus(
    val isConnected: Boolean,
    val clientIdConfigured: Boolean,
    val customClientId: String,
    val email: String,
    val displayName: String,
    val lastSyncMs: Long
)

/**
 * Manages Google OAuth 2.0 Authorization Code + PKCE via AppAuth, encrypted token storage,
 * silent refresh, and HTTPS revocation. Never logs access or refresh tokens.
 */
class GoogleAuthManager(
    private val context: Context,
    private val credentialStore: SecureCredentialStore = SecureCredentialStore(context)
) {

    companion object {
        private const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        private const val REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke"
        private const val USERINFO_ENDPOINT = "https://openidconnect.googleapis.com/v1/userinfo"
        private const val REDIRECT_URI = "com.auralis.music:/oauth2redirect"
        private const val SCOPES = "openid profile email https://www.googleapis.com/auth/youtube.readonly"
        private const val TIMEOUT_MS = 10_000
    }

    private val serviceConfig = AuthorizationServiceConfiguration(
        Uri.parse(AUTH_ENDPOINT),
        Uri.parse(TOKEN_ENDPOINT)
    )

    fun getCustomClientId(): String = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_CLIENT_ID)

    fun saveCustomClientId(clientId: String) {
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_CLIENT_ID, clientId.trim())
    }

    fun getEffectiveClientId(): String {
        return getCustomClientId().ifBlank { BuildConfig.GOOGLE_OAUTH_CLIENT_ID.trim() }
    }

    fun getAccountStatus(): GoogleAccountStatus {
        val accessToken = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN)
        val refreshToken = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN)
        val email = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_EMAIL)
        val name = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_NAME)
        val lastSync = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_LAST_SYNC_MS).toLongOrNull() ?: 0L
        val effectiveClientId = getEffectiveClientId()
        return GoogleAccountStatus(
            isConnected = accessToken.isNotBlank() || refreshToken.isNotBlank(),
            clientIdConfigured = effectiveClientId.isNotBlank(),
            customClientId = getCustomClientId(),
            email = email,
            displayName = name,
            lastSyncMs = lastSync
        )
    }

    fun markSyncedNow(nowMs: Long = System.currentTimeMillis()) {
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_LAST_SYNC_MS, nowMs.toString())
    }

    fun buildAuthIntent(): Result<Intent> {
        val clientId = getEffectiveClientId()
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("Google OAuth Client ID is not configured. See docs/GOOGLE_OAUTH_SETUP.md."))
        }
        val request = AuthorizationRequest.Builder(
            serviceConfig,
            clientId,
            ResponseTypeValues.CODE,
            Uri.parse(REDIRECT_URI)
        )
            .setScope(SCOPES)
            .build()
        val authService = AuthorizationService(context)
        return try {
            Result.success(authService.getAuthorizationRequestIntent(request))
        } finally {
            authService.dispose()
        }
    }

    suspend fun handleAuthResponseIntent(data: Intent?): Result<GoogleAccountStatus> {
        if (data == null) {
            return Result.failure(IllegalStateException("Google sign-in was cancelled."))
        }
        val response = AuthorizationResponse.fromIntent(data)
        val ex = AuthorizationException.fromIntent(data)
        if (response == null) {
            val msg = ex?.errorDescription ?: ex?.message ?: "Google sign-in failed or cancelled."
            return Result.failure(IllegalStateException(msg))
        }

        val tokenResult = suspendCancellableCoroutine<Result<Unit>> { cont ->
            val authService = AuthorizationService(context)
            authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, tokenEx ->
                authService.dispose()
                if (tokenResponse != null && !tokenResponse.accessToken.isNullOrBlank()) {
                    val access = tokenResponse.accessToken!!
                    val refresh = tokenResponse.refreshToken ?: ""
                    val expiresAt = tokenResponse.accessTokenExpirationTime ?: (System.currentTimeMillis() + 3600_000L)
                    credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN, access)
                    if (refresh.isNotBlank()) {
                        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN, refresh)
                    }
                    credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_EXPIRES_AT_MS, expiresAt.toString())
                    parseIdTokenProfile(tokenResponse.idToken)
                    cont.resume(Result.success(Unit))
                } else {
                    val errMsg = tokenEx?.errorDescription ?: tokenEx?.message ?: "Token exchange failed."
                    cont.resume(Result.failure(IllegalStateException(errMsg)))
                }
            }
        }

        if (tokenResult.isFailure) {
            return Result.failure(tokenResult.exceptionOrNull() ?: Exception("Token exchange failed"))
        }

        // Fetch userinfo if ID token did not populate email/name
        val status = getAccountStatus()
        if (status.email.isBlank()) {
            fetchUserInfoProfile()
        }
        return Result.success(getAccountStatus())
    }

    private fun parseIdTokenProfile(idToken: String?) {
        if (idToken.isNullOrBlank()) return
        try {
            val parts = idToken.split(".")
            if (parts.size < 2) return
            val payloadJson = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING), Charsets.UTF_8)
            val obj = JSONObject(payloadJson)
            val email = obj.optString("email")
            val name = obj.optString("name")
            if (email.isNotBlank()) credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_EMAIL, email)
            if (name.isNotBlank()) credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_NAME, name)
        } catch (_: Exception) {
        }
    }

    private suspend fun fetchUserInfoProfile() = withContext(Dispatchers.IO) {
        val token = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN)
        if (token.isBlank()) return@withContext
        try {
            val conn = (URL(USERINFO_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val obj = JSONObject(body)
                val email = obj.optString("email")
                val name = obj.optString("name")
                if (email.isNotBlank()) credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_EMAIL, email)
                if (name.isNotBlank()) credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_NAME, name)
            }
            conn.disconnect()
        } catch (_: Exception) {
        }
    }

    suspend fun ensureValidAccessToken(): Result<String> = withContext(Dispatchers.IO) {
        val access = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN)
        val refresh = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN)
        val expiresAt = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_EXPIRES_AT_MS).toLongOrNull() ?: 0L

        if (access.isNotBlank() && !TokenExpiryPolicy.isTokenExpiringSoon(expiresAt)) {
            return@withContext Result.success(access)
        }

        if (!TokenExpiryPolicy.shouldRefreshToken(access, refresh, expiresAt)) {
            return@withContext Result.failure(IllegalStateException("Google session expired. Please reconnect your Google Account."))
        }

        val clientId = getEffectiveClientId()
        if (clientId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Google OAuth Client ID is missing."))
        }

        try {
            val body = "grant_type=refresh_token" +
                "&client_id=${URLEncoder.encode(clientId, "UTF-8")}" +
                "&refresh_token=${URLEncoder.encode(refresh, "UTF-8")}"
            val conn = (URL(TOKEN_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val responseText = if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else {
                ""
            }
            conn.disconnect()
            if (code in 200..299 && responseText.isNotBlank()) {
                val obj = JSONObject(responseText)
                val newAccess = obj.optString("access_token")
                val expiresInSec = obj.optLong("expires_in", 3600L)
                if (newAccess.isNotBlank()) {
                    val newExpiresAt = System.currentTimeMillis() + expiresInSec * 1000L
                    credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN, newAccess)
                    credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_EXPIRES_AT_MS, newExpiresAt.toString())
                    return@withContext Result.success(newAccess)
                }
            }
            Result.failure(IllegalStateException("Failed to refresh Google access token (HTTP $code). Please reconnect."))
        } catch (e: Exception) {
            Log.w("AURALIS_AUTH", "Token refresh failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    suspend fun signOutAndRevoke(): Unit = withContext(Dispatchers.IO) {
        val refresh = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN)
        val access = credentialStore.getSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN)
        val tokenToRevoke = refresh.ifBlank { access }
        if (tokenToRevoke.isNotBlank()) {
            try {
                val body = "token=${URLEncoder.encode(tokenToRevoke, "UTF-8")}"
                val conn = (URL(REVOKE_ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {
                // Local sign-out proceeds even if network revocation fails
            }
        }
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCESS_TOKEN, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_REFRESH_TOKEN, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_EXPIRES_AT_MS, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_EMAIL, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_ACCOUNT_NAME, "")
        credentialStore.putSecret(SecureCredentialStore.KEY_GOOGLE_LAST_SYNC_MS, "")
    }
}
