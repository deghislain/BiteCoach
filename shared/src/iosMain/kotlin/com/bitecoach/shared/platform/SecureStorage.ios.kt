package com.bitecoach.shared.platform

import platform.CoreFoundation.CFDictionaryRef
import platform.Foundation.NSData
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value

/**
 * iOS actual for [SecureStorage].
 *
 * Token storage  — Keychain Services (kSecClassGenericPassword,
 *                  kSecAttrAccessibleWhenUnlockedThisDeviceOnly).
 * DB passphrase  — 32 random bytes stored as raw NSData in the Keychain under a
 *                  fixed account label (generated once, then retrieved on subsequent
 *                  launches). Using raw bytes avoids the lossy String round-trip
 *                  that corrupted the passphrase when it contained non-UTF-8 byte
 *                  sequences. (OWASP M9 / M10)
 *
 * Bug fixes applied:
 *  1. kSecAttrAccessible key was incorrectly passed as the string "accessible".
 *     The correct key is [kSecAttrAccessible] (a CFStringRef constant).
 *  2. getDatabasePassphrase previously converted binary bytes to/from a Kotlin
 *     String, which is lossy for byte values > 127. Passphrase is now stored and
 *     retrieved directly as NSData.
 *
 * TODO (Phase M7.2): Replace the Keychain-persisted passphrase with a
 *   Secure Enclave P-256 key used for ECDH key derivation, mirroring
 *   Android's HMAC-Keystore approach.
 */
@OptIn(ExperimentalForeignApi::class)
actual class SecureStorage {

    // ── String token storage (Firebase ID token etc.) ─────────────────────────

    actual fun saveToken(key: String, value: String) {
        val data = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        deleteItem(key) // remove existing entry before inserting to avoid duplicates
        val query = keychainQuery(key).apply { setValue(data, kSecValueData) }
        SecItemAdd(query as CFDictionaryRef, null)
    }

    actual fun getToken(key: String): String? {
        val data = getRawData(key) ?: return null
        return platform.Foundation.NSString.create(data, NSUTF8StringEncoding) as? String
    }

    actual fun clear() {
        // Remove all items for the app service identifier
        val query = NSMutableDictionary().apply {
            setValue(kSecClassGenericPassword, kSecClass)
            setValue(SERVICE_ID, kSecAttrService)
        }
        SecItemDelete(query as CFDictionaryRef)
    }

    // ── Database passphrase (raw bytes — no String conversion) ────────────────

    /**
     * Returns the persistent 32-byte database passphrase.
     *
     * Unlike token storage, the passphrase is stored and retrieved as raw NSData
     * so there is no charset encoding/decoding step that could corrupt bytes ≥ 128.
     * On first call a cryptographically random 32-byte key is generated via
     * SecRandomCopyBytes and persisted in the Keychain.
     */
    actual fun getDatabasePassphrase(): ByteArray {
        getRawData(DB_PASSPHRASE_KEY)?.let { return nsDataToByteArray(it) }

        // First run — generate a fresh random 32-byte passphrase.
        val passphrase = ByteArray(32)
        platform.Security.SecRandomCopyBytes(
            platform.Security.kSecRandomDefault,
            passphrase.size.toULong(),
            passphrase,
        )
        saveRawData(DB_PASSPHRASE_KEY, passphrase)
        return passphrase
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private fun deleteItem(key: String) {
        SecItemDelete(keychainQuery(key) as CFDictionaryRef)
    }

    private fun getRawData(key: String): NSData? {
        val query = keychainQuery(key).apply {
            setValue(kSecMatchLimitOne, kSecMatchLimit)
            setValue(true, kSecReturnData)
        }
        memScoped {
            val result = alloc<kotlinx.cinterop.ObjCObjectVar<platform.Foundation.NSObject?>>()
            val status = SecItemCopyMatching(query as CFDictionaryRef, result.ptr)
            if (status != 0) return null
            return result.value as? NSData
        }
    }

    private fun saveRawData(key: String, bytes: ByteArray) {
        val data = platform.Foundation.NSData.create(
            bytes = kotlinx.cinterop.refTo(bytes[0]),
            length = bytes.size.toULong(),
        )
        deleteItem(key)
        val query = keychainQuery(key).apply { setValue(data, kSecValueData) }
        SecItemAdd(query as CFDictionaryRef, null)
    }

    @OptIn(kotlinx.cinterop.BetaInteropApi::class)
    private fun nsDataToByteArray(data: NSData): ByteArray =
        ByteArray(data.length.toInt()).also { bytes ->
            platform.Foundation.NSData.create(data).getBytes(
                kotlinx.cinterop.refTo(bytes[0]).reinterpret(),
                data.length,
            )
        }

    /**
     * Base Keychain query for the BiteCoach app.
     *
     * FIX: previously passed the string "accessible" as the key for the
     * kSecAttrAccessible attribute, which silently stored the item without
     * the accessibility restriction, making it accessible in any device state.
     * The correct key is the [kSecAttrAccessible] constant. (OWASP M9)
     */
    private fun keychainQuery(key: String) = NSMutableDictionary().apply {
        setValue(kSecClassGenericPassword, kSecClass)
        setValue(SERVICE_ID, kSecAttrService)
        setValue(key, kSecAttrAccount)
        // FIXED: use the proper kSecAttrAccessible constant as the dictionary key,
        // not the raw string "accessible".
        setValue(kSecAttrAccessibleWhenUnlockedThisDeviceOnly, kSecAttrAccessible)
    }

    private companion object {
        const val SERVICE_ID        = "com.bitecoach.app"
        const val DB_PASSPHRASE_KEY = "bitecoach_db_passphrase_v1"
    }
}
