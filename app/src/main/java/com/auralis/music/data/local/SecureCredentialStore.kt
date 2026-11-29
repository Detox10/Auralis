package com.auralis.music.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores scrobbler/integration credentials using Android Keystore AES-256-GCM.
 * Never logs secret values.
 */
class SecureCredentialStore(context: Context) {

    companion object {
        private const val KEY_ALIAS = "auralis_integrations_aes_key"
        private const val PREFS_NAME = "auralis_secure_integrations"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12

        const val KEY_LISTENBRAINZ_TOKEN = "listenbrainz_token"
        const val KEY_LASTFM_API_KEY = "lastfm_api_key"
        const val KEY_LASTFM_API_SECRET = "lastfm_api_secret"
        const val KEY_LASTFM_SESSION_KEY = "lastfm_session_key"
        const val KEY_DISCORD_WEBHOOK_URL = "discord_webhook_url"

        const val KEY_GOOGLE_CLIENT_ID = "google_oauth_client_id"
        const val KEY_GOOGLE_ACCESS_TOKEN = "google_access_token"
        const val KEY_GOOGLE_REFRESH_TOKEN = "google_refresh_token"
        const val KEY_GOOGLE_EXPIRES_AT_MS = "google_expires_at_ms"
        const val KEY_GOOGLE_ACCOUNT_EMAIL = "google_account_email"
        const val KEY_GOOGLE_ACCOUNT_NAME = "google_account_name"
        const val KEY_GOOGLE_LAST_SYNC_MS = "google_last_sync_ms"

        const val KEY_TRANSLATE_API_KEY = "lyrics_translate_api_key"
        const val KEY_SMB_PASSWORD = "smb_password"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun putSecret(key: String, value: String) {
        if (value.isBlank()) {
            prefs.edit().remove(key).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        prefs.edit().putString(key, encoded).apply()
    }

    fun getSecret(key: String): String {
        val encoded = prefs.getString(key, null) ?: return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH) return ""
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val ciphertext = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun isEnabled(toggleKey: String): Boolean = prefs.getBoolean(toggleKey, false)

    fun setEnabled(toggleKey: String, enabled: Boolean) {
        prefs.edit().putBoolean(toggleKey, enabled).apply()
    }
}
