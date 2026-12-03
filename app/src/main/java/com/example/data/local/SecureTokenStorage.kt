package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM token & sync metadata storage.
 * Falls back gracefully when running inside JVM/Robolectric unit tests without AndroidKeyStore.
 */
class SecureTokenStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveTokens(accessToken: String, refreshToken: String, userUuid: String = "") {
        prefs.edit {
            putString(KEY_ACCESS_TOKEN, encrypt(accessToken))
            putString(KEY_REFRESH_TOKEN, encrypt(refreshToken))
            if (userUuid.isNotBlank()) {
                putString(KEY_USER_UUID, userUuid)
            }
        }
    }

    fun getAccessToken(): String {
        val raw = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return ""
        return decrypt(raw)
    }

    fun getRefreshToken(): String {
        val raw = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return ""
        return decrypt(raw)
    }

    fun getUserUuid(): String = prefs.getString(KEY_USER_UUID, null).orEmpty()

    fun getLastSyncTimestamp(): Long = prefs.getLong(KEY_LAST_SYNC_TS, 0L)

    fun setLastSyncTimestamp(timestamp: Long) {
        prefs.edit { putLong(KEY_LAST_SYNC_TS, timestamp) }
    }

    fun getLastServerVersion(): Long = prefs.getLong(KEY_LAST_SERVER_VERSION, 0L)

    fun setLastServerVersion(version: Long) {
        prefs.edit { putLong(KEY_LAST_SERVER_VERSION, version) }
    }

    fun getLastSyncStatusMessage(): String =
        prefs.getString(KEY_LAST_SYNC_MESSAGE, "آماده همگام‌سازی").orEmpty()

    fun setLastSyncStatusMessage(message: String) {
        prefs.edit { putString(KEY_LAST_SYNC_MESSAGE, message) }
    }

    fun hasSession(): Boolean = getAccessToken().isNotBlank() || getRefreshToken().isNotBlank()

    fun clearTokens() {
        prefs.edit {
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_UUID)
        }
    }

    fun clearAll() {
        prefs.edit { clear() }
    }

    private fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            val secretKey = getOrCreateSecretKey() ?: return "$PLAIN_PREFIX$plainText"
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            "$ENC_PREFIX${Base64.encodeToString(combined, Base64.NO_WRAP)}"
        } catch (_: Exception) {
            "$PLAIN_PREFIX$plainText"
        }
    }

    private fun decrypt(stored: String): String {
        if (stored.isBlank()) return ""
        if (stored.startsWith(PLAIN_PREFIX)) {
            return stored.removePrefix(PLAIN_PREFIX)
        }
        if (!stored.startsWith(ENC_PREFIX)) {
            return stored
        }
        return try {
            val secretKey = getOrCreateSecretKey() ?: return ""
            val payload = Base64.decode(stored.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            if (payload.size <= GCM_IV_LENGTH) return ""
            val iv = payload.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = payload.copyOfRange(GCM_IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "first_aid_secure_tokens"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "first_aid_mtdev_jwt_aes_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val ENC_PREFIX = "enc:"
        private const val PLAIN_PREFIX = "raw:"

        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_UUID = "user_uuid"
        private const val KEY_LAST_SYNC_TS = "last_sync_timestamp"
        private const val KEY_LAST_SERVER_VERSION = "last_server_version"
        private const val KEY_LAST_SYNC_MESSAGE = "last_sync_message"
    }
}
