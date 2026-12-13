package com.bitecoach.shared.platform

import platform.Foundation.NSData
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.Security.SecKeyCreateRandomKey
import platform.Security.SecKeyCopyExternalRepresentation
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeySizeInBits
import platform.Security.kSecAttrKeyTypeEC
import platform.Security.kSecAttrTokenID
import platform.Security.kSecAttrTokenIDSecureEnclave
import platform.CoreFoundation.CFDictionaryRef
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
 * DB passphrase  — 32-byte random key stored in the Keychain under a fixed
 *                  account label (generated once, then retrieved on subsequent
 *                  launches). Devices with Secure Enclave can optionally upgrade
 *                  to a hardware-backed key (Phase M7).
 *
 * TODO (Phase M7.2): Replace the Keychain-persisted passphrase with a
 *   Secure Enclave P-256 key used for ECDH key derivation, mirroring
 *   Android's HMAC-Keystore approach.
 */
@OptIn(ExperimentalForeignApi::class)
actual class SecureStorage {

    actual fun saveToken(key: String, value: String) {
        val data = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        deleteItem(key) // remove existing entry before inserting to avoid duplicates
        val query = keychainQuery(key).apply { setValue(data, kSecValueData) }
        SecItemAdd(query as CFDictionaryRef, null)
    }

    actual fun getToken(key: String): String? {
        val query = keychainQuery(key).apply {
            setValue(kSecMatchLimitOne, kSecMatchLimit)
            setValue(true, kSecReturnData)
        }
        memScoped {
            val result = alloc<kotlinx.cinterop.ObjCObjectVar<platform.Foundation.NSObject?>>()
            val status = SecItemCopyMatching(query as CFDictionaryRef, result.ptr)
            if (status != 0) return null
            val data = result.value as? NSData ?: return null
            return platform.Foundation.NSString.create(data, NSUTF8StringEncoding) as? String
        }
    }

    actual fun clear() {
        // Remove all items for the app service identifier
        val query = NSMutableDictionary().apply {
            setValue(kSecClassGenericPassword, kSecClass)
            setValue(SERVICE_ID, kSecAttrService)
        }
        SecItemDelete(query as CFDictionaryRef)
    }

    actual fun getDatabasePassphrase(): ByteArray {
        val existing = getToken(DB_PASSPHRASE_KEY)
        if (existing != null) return existing.encodeToByteArray()
        // Generate a random 32-byte passphrase and persist it in the Keychain
        val passphrase = ByteArray(32).also { platform.Security.SecRandomCopyBytes(
            platform.Security.kSecRandomDefault, it.size.toULong(), it
        ) }
        saveToken(DB_PASSPHRASE_KEY, passphrase.decodeToString())
        return passphrase
    }

    private fun deleteItem(key: String) {
        SecItemDelete(keychainQuery(key) as CFDictionaryRef)
    }

    private fun keychainQuery(key: String) = NSMutableDictionary().apply {
        setValue(kSecClassGenericPassword, kSecClass)
        setValue(SERVICE_ID, kSecAttrService)
        setValue(key, kSecAttrAccount)
        setValue(kSecAttrAccessibleWhenUnlockedThisDeviceOnly, "accessible")
    }

    private companion object {
        const val SERVICE_ID        = "com.bitecoach.app"
        const val DB_PASSPHRASE_KEY = "bitecoach_db_passphrase_v1"
    }
}
