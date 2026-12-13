package com.bitecoach.shared.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/**
 * Android actual for [SecureStorage].
 *
 * Mirrors the logic from the existing [com.bitecoach.data.security.SecureTokenStore];
 * ported here so the shared module can use it without depending on :data.
 *
 * Token storage  — EncryptedSharedPreferences (AES-256-GCM, Android Keystore master key).
 * DB passphrase  — HMAC-SHA256 via a device-bound HmacSHA256 key in Android Keystore.
 */
actual class SecureStorage(private val context: Context) {

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context, MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .setRequestStrongBoxBacked(false)
            .build()
    }

    private val encryptedPrefs by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    actual fun saveToken(key: String, value: String) {
        encryptedPrefs.edit().putString(key, value).apply()
    }

    actual fun getToken(key: String): String? =
        encryptedPrefs.getString(key, null)

    actual fun clear() {
        encryptedPrefs.edit().clear().apply()
    }

    actual fun getDatabasePassphrase(): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }
        val secretKey: SecretKey = if (keyStore.containsAlias(DB_KEY_ALIAS)) {
            (keyStore.getEntry(DB_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            generateDbKey()
        }
        val mac = Mac.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256)
        mac.init(secretKey)
        return mac.doFinal(DB_PASSPHRASE_LABEL)
    }

    private fun generateDbKey(): SecretKey {
        val kg = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            ANDROID_KEYSTORE,
        )
        kg.init(
            KeyGenParameterSpec.Builder(
                DB_KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
            )
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return kg.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val MASTER_KEY_ALIAS = "bitecoach_master_key"
        const val DB_KEY_ALIAS     = "bitecoach_db_key"
        const val PREFS_FILE_NAME  = "bitecoach_secure_prefs"
        val DB_PASSPHRASE_LABEL    = "bitecoach_db_passphrase_v1".toByteArray()
    }
}
