package com.bitecoach.shared.platform

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.bitecoach.db.BiteCoachDatabase

/**
 * iOS actual for [DatabaseDriverFactory].
 * Opens the SQLite database via SQLDelight's NativeSqliteDriver.
 *
 * TODO (Phase M2.2): Switch to the SQLCipher-encrypted native driver once
 *   the sqlcipher-ios CocoaPod is integrated in the Xcode project.
 *   The passphrase is already available via [secureStorage.getDatabasePassphrase()].
 */
actual class DatabaseDriverFactory(
    private val secureStorage: SecureStorage,
) {
    actual fun createDriver(): SqlDriver {
        // Passphrase available for Phase M2.2 SQLCipher upgrade:
        // val passphrase = secureStorage.getDatabasePassphrase()
        return NativeSqliteDriver(BiteCoachDatabase.Schema, "bitecoach.db")
    }
}
