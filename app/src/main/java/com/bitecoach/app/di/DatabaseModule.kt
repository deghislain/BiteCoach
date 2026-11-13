package com.bitecoach.app.di

import android.content.Context
import androidx.room.Room
import com.bitecoach.data.local.BiteCoachDatabase
import com.bitecoach.data.security.SecureTokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.sqlcipher.database.SupportFactory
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
        // Passphrase derived from an AES-256 key stored in the Android Keystore.
        // The key is generated on first run and never leaves the Keystore on
        // devices with hardware-backed security.
        val passphrase = secureTokenStore.getDatabasePassphrase()
        val factory    = SupportFactory(passphrase)

        return Room.databaseBuilder(
            context,
            BiteCoachDatabase::class.java,
            "bitecoach.db",
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration()   // Replace with proper migrations before prod
            .build()
    }

    @Provides fun provideUserDao(db: BiteCoachDatabase)         = db.userDao()
    @Provides fun provideFamilyMemberDao(db: BiteCoachDatabase) = db.familyMemberDao()
    @Provides fun provideProductDao(db: BiteCoachDatabase)      = db.productDao()
    @Provides fun provideGroceryListDao(db: BiteCoachDatabase)  = db.groceryListDao()
    @Provides fun provideListItemDao(db: BiteCoachDatabase)     = db.listItemDao()
    @Provides fun providePriceDealDao(db: BiteCoachDatabase)    = db.priceDealDao()
}
