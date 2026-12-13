package com.bitecoach.shared.platform

/**
 * Platform-specific secure credential storage.
 *
 * Android actual  — EncryptedSharedPreferences backed by Android Keystore (AES-256-GCM).
 * iOS actual      — Keychain Services API (kSecClassGenericPassword,
 *                   kSecAttrAccessibleWhenUnlockedThisDeviceOnly).
 */
expect class SecureStorage() {
    /** Persist [value] under [key] in platform-secure storage. */
    fun saveToken(key: String, value: String)

    /** Retrieve the value for [key], or null if absent. */
    fun getToken(key: String): String?

    /** Wipe all entries (call on logout). */
    fun clear()

    /**
     * Derive a stable 32-byte passphrase for the SQLCipher database using a
     * device-bound hardware key (Android Keystore HMAC / iOS Secure Enclave).
     * The returned array should be zeroed by the caller after use.
     */
    fun getDatabasePassphrase(): ByteArray
}
