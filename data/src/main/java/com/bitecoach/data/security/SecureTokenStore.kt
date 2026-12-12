package com.bitecoach.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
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
 * - **Database passphrase** is derived by HMAC-signing a fixed label with an
 *   HmacSHA256 key stored in the Android Keystore. The raw key bytes never
 *   leave the Keystore; only the HMAC output (32 bytes) is used as the
 *   SQLCipher passphrase.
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
     * Returns a stable 32-byte passphrase for the SQLCipher database derived
     * by HMAC-signing [DB_PASSPHRASE_LABEL] with the device-bound Keystore key.
     *
     * Android Keystore keys are never extractable ([SecretKey.encoded] is always
     * null for hardware-backed keys). Instead we use the key for its intended
     * purpose — a MAC operation — and use the 32-byte HMAC output as the
     * passphrase. The passphrase is deterministic: same key → same output.
     *
     * The returned [ByteArray] should be zeroed after use.
     */
    fun getDatabasePassphrase(): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }
        val secretKey: SecretKey = if (keyStore.containsAlias(DB_KEY_ALIAS)) {
            (keyStore.getEntry(DB_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            generateDbKey()
        }
        // Derive a 32-byte passphrase via HMAC-SHA256; the key never leaves the Keystore.
        val mac = Mac.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256)
        mac.init(secretKey)
        return mac.doFinal(DB_PASSPHRASE_LABEL)
    }

    private fun generateDbKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            ANDROID_KEYSTORE,
        )
        // PURPOSE_SIGN alone is insufficient for HmacSHA256 keys on Android Keystore
        // (API 23+). PURPOSE_SIGN | PURPOSE_VERIFY is required; for MAC operations
        // Android maps SIGN→MAC internally, but the spec must include both flags or
        // the KeyGenerator throws InvalidAlgorithmParameterException on first run.
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                DB_KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
            )
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return keyGenerator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE  = "AndroidKeyStore"
        const val MASTER_KEY_ALIAS  = "bitecoach_master_key"
        const val DB_KEY_ALIAS      = "bitecoach_db_key"
        const val PREFS_FILE_NAME   = "bitecoach_secure_prefs"
        const val KEY_ID_TOKEN      = "firebase_id_token"
        val DB_PASSPHRASE_LABEL     = "bitecoach_db_passphrase_v1".toByteArray()
    }
}
