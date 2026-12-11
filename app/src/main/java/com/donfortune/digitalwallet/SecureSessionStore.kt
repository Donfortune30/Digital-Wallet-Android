package com.donfortune.digitalwallet

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the short-lived API session encrypted with an AES key held by Android Keystore.
 * The key is never exported to app preferences or written to disk by the application.
 */
class SecureSessionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun save(session: AuthSession) {
        require(session.token.isNotBlank() && session.fullName.isNotBlank()) {
            "A valid authenticated session is required."
        }
        try {
            val payload = JSONObject()
                .put("token", session.token)
                .put("fullName", session.fullName)
                .toString()
                .toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(payload)
            val saved = preferences.edit()
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .commit()
            check(saved) { "Could not save the secure session." }
        } catch (error: Exception) {
            throw IllegalStateException("Could not securely save your session. Please sign in again.")
        }
    }

    fun load(): AuthSession? {
        val encodedIv = preferences.getString(KEY_IV, null) ?: return null
        val encodedCiphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: run {
            clear()
            return null
        }
        return try {
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            val ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val payload = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
            val token = payload.optString("token")
            val fullName = payload.optString("fullName")
            if (token.isBlank() || fullName.isBlank()) {
                clear()
                null
            } else {
                AuthSession(token, fullName)
            }
        } catch (_: Exception) {
            clear()
            null
        }
    }

    fun markBackgrounded() {
        preferences.edit().putLong(KEY_BACKGROUND_AT, System.currentTimeMillis()).apply()
    }

    /** Returns true only when the app was continuously in the background for at least five minutes. */
    fun consumeExpiredBackground(): Boolean {
        val backgroundAt = preferences.getLong(KEY_BACKGROUND_AT, 0L)
        preferences.edit().remove(KEY_BACKGROUND_AT).apply()
        return backgroundAt > 0L &&
            System.currentTimeMillis() - backgroundAt >= INACTIVITY_TIMEOUT_MS
    }

    fun clear() {
        preferences.edit().clear().commit()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "wallet_secure_session"
        const val KEY_IV = "session_iv"
        const val KEY_CIPHERTEXT = "session_ciphertext"
        const val KEY_BACKGROUND_AT = "session_backgrounded_at"
        const val INACTIVITY_TIMEOUT_MS = 5 * 60 * 1000L
        const val KEY_ALIAS = "wallet_session_aes_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
    }
}
