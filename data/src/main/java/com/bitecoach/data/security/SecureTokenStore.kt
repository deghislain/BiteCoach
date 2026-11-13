package com.bitecoach.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides secure credential storage backed by the Android Keystore.
 *
 * - **Firebase ID tokens** are stored in [EncryptedSharedPreferences],
 *   whose master key lives in the Android Keystore (AES-256-GCM, hardware-backed
 *   on devices that support it).
 *
 * - **Database passphrase** is derived from a dedicated AES key stored in the
 *   Android Keystore. The raw key bytes are used as the SQLCipher passphrase so the
 *   database can never be opened without the device's Keystore.
 *
 * OWASP M9 / M10 — no plaintext credentials ever written to disk.
 */
@Singleton
class SecureTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    // ── EncryptedSharedPreferences ────────────────────────────────────────────

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context, MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .setRequestStrongBoxBacked(false)   // falls back gracefully on devices without StrongBox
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

    /** Save the Firebase ID token after login / token refresh. */
    fun saveIdToken(token: String) {
        encryptedPrefs.edit().putString(KEY_ID_TOKEN, token).apply()
    }

    /** Returns the stored Firebase ID token, or null if not logged in. */
    fun getIdToken(): String? = encryptedPrefs.getString(KEY_ID_TOKEN, null)

    /** Clears all stored credentials on logout. */
    fun clearAll() {
        encryptedPrefs.edit().clear().apply()
    }

    // ── Database passphrase ───────────────────────────────────────────────────

    /**
     * Returns a stable 32-byte passphrase for the SQLCipher database.
     * The underlying AES-256 key is generated once and stored in the
     * Android Keystore; subsequent calls return the same key bytes.
     *
     * **Important**: the returned [ByteArray] should be zeroed after use
     * to minimise its time in memory.
     */
    fun getDatabasePassphrase(): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }
        val secretKey: SecretKey = if (keyStore.containsAlias(DB_KEY_ALIAS)) {
            (keyStore.getEntry(DB_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            generateDbKey()
        }
        return secretKey.encoded
            ?: throw IllegalStateException(
                "Android Keystore key is not extractable on this device. " +
                "Use a hardware-backed key with extractable=false and derive a passphrase from an HMAC instead.",
            )
    }

    private fun generateDbKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                DB_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)   // no biometric gate for DB unlock
                .build(),
        )
        return keyGenerator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val MASTER_KEY_ALIAS = "bitecoach_master_key"
        const val DB_KEY_ALIAS     = "bitecoach_db_key"
        const val PREFS_FILE_NAME  = "bitecoach_secure_prefs"
        const val KEY_ID_TOKEN     = "firebase_id_token"
    }
}
