package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
data class UserSession(
    val token: String,
    val username: String,
    val status: String,
    val expiresAt: String = "",
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val userId: String = "",
    val refreshToken: String = ""
) {
    /**
     * Enforces active account status and optional expiration timestamp.
     * - If [expiresAt] is set (non-blank), the timestamp must be in the future.
     * - If [expiresAt] is blank, the account has no expiration limit and only [status] must be active.
     */
    fun isActiveAndValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (token.isBlank() || username.isBlank()) return false
        if (!status.equals("active", ignoreCase = true)) return false
        if (expiresAt.isBlank()) return true
        val expiryMillis = parseExpiryMillis(expiresAt) ?: return false
        return expiryMillis > nowMillis
    }

    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Long? {
        val expiryMillis = parseExpiryMillis(expiresAt) ?: return null
        val diff = expiryMillis - nowMillis
        return if (diff <= 0L) 0L else (diff / 86_400_000L)
    }

    companion object {
        fun parseExpiryMillis(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            trimmed.toLongOrNull()?.let { numeric ->
                return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
            }
            return runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }.getOrNull()
                ?: runCatching { LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
                ?: runCatching {
                    LocalDate.parse(trimmed)
                        .plusDays(1)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli() - 1L
                }.getOrNull()
        }
    }
}

/**
 * Stores user session credentials encrypted at rest using an Android Keystore AES-256-GCM key.
 */
class SecureSessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun saveSession(session: UserSession) {
        val plaintext = json.encodeToString(session).toByteArray(StandardCharsets.UTF_8)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        prefs.edit()
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(KEY_PAYLOAD, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .apply()
    }

    fun getSession(): UserSession? {
        val ivBase64 = prefs.getString(KEY_IV, null) ?: return null
        val payloadBase64 = prefs.getString(KEY_PAYLOAD, null) ?: return null
        return runCatching {
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(payloadBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            val decrypted = cipher.doFinal(ciphertext)
            json.decodeFromString<UserSession>(String(decrypted, StandardCharsets.UTF_8))
        }.getOrElse {
            clearSession()
            null
        }
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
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

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "kalar_flix_session_aes_key"
        private const val PREFS_NAME = "kalar_flix_encrypted_session"
        private const val KEY_IV = "session_iv"
        private const val KEY_PAYLOAD = "session_payload"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}
