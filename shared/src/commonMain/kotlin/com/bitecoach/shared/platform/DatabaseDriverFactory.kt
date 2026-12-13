package com.bitecoach.shared.platform

import app.cash.sqldelight.db.SqlDriver

/**
 * Provides the platform-specific [SqlDriver] used by SQLDelight.
 *
 * Android actual — `AndroidSqliteDriver` (wraps SQLCipher-encrypted SQLite).
 * iOS actual     — `NativeSqliteDriver` (wraps SQLCipher-encrypted SQLite
 *                  via the sqlcipher-ios pod).
 *
 * Both actuals retrieve the database passphrase from [SecureStorage] before
 * opening the database.
 */
expect class DatabaseDriverFactory(secureStorage: SecureStorage) {
    fun createDriver(): SqlDriver
}
