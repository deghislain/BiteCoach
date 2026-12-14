package com.bitecoach.data.di

import android.content.Context
import androidx.room.Room
import com.bitecoach.data.BuildConfig
import com.bitecoach.data.local.BiteCoachDatabase
import com.bitecoach.data.security.SecureTokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        secureTokenStore: SecureTokenStore,
    ): BiteCoachDatabase {
        val builder = Room.databaseBuilder(
            context, BiteCoachDatabase::class.java, "bitecoach.db"
        )
            .addMigrations(
                BiteCoachDatabase.MIGRATION_1_2,
                BiteCoachDatabase.MIGRATION_2_3,
                BiteCoachDatabase.MIGRATION_3_4,
                BiteCoachDatabase.MIGRATION_4_5,
            )
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)

        if (!BuildConfig.DEBUG) {
            // Release only: encrypt the database with SQLCipher.
            // Debug builds use plain Room so the app works on x86_64 emulators
            // where SQLCipher's native library has known JNI symbol issues.
            // Keystore + passphrase derivation are blocking I/O — run on IO dispatcher.
            val passphrase = runBlocking(Dispatchers.IO) {
                secureTokenStore.getDatabasePassphrase()
            }
            try {
                builder.openHelperFactory(SupportOpenHelperFactory(passphrase))
            } finally {
                passphrase.fill(0)
            }
        }

        return builder.build()
    }

    @Provides fun provideUserDao(db: BiteCoachDatabase)         = db.userDao()
    @Provides fun provideFamilyMemberDao(db: BiteCoachDatabase) = db.familyMemberDao()
    @Provides fun provideProductDao(db: BiteCoachDatabase)      = db.productDao()
    @Provides fun provideGroceryListDao(db: BiteCoachDatabase)  = db.groceryListDao()
    @Provides fun provideListItemDao(db: BiteCoachDatabase)     = db.listItemDao()
    @Provides fun providePriceDealDao(db: BiteCoachDatabase)    = db.priceDealDao()
    @Provides fun provideChatMessageDao(db: BiteCoachDatabase)  = db.chatMessageDao()
}
