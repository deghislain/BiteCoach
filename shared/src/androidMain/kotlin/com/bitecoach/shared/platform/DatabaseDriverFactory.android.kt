package com.bitecoach.shared.platform

import android.content.Context
import com.bitecoach.db.BiteCoachDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import net.sqlcipher.database.SupportFactory

/**
 * Android actual for [DatabaseDriverFactory].
 * Opens the SQLCipher-encrypted SQLite database using the passphrase from [SecureStorage].
 */
actual class DatabaseDriverFactory(
    private val context: Context,
    private val secureStorage: SecureStorage,
) {
    actual fun createDriver(): SqlDriver {
        val passphrase = secureStorage.getDatabasePassphrase()
        val factory = SupportFactory(passphrase)
        passphrase.fill(0) // zero passphrase immediately after use
        return AndroidSqliteDriver(
            schema  = BiteCoachDatabase.Schema,
            context = context,
            name    = "bitecoach.db",
            factory = factory,
        )
    }
}
