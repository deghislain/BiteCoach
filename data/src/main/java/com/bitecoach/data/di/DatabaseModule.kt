package com.bitecoach.data.di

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
        val passphrase = secureTokenStore.getDatabasePassphrase()
        val factory    = SupportFactory(passphrase)
        return Room.databaseBuilder(context, BiteCoachDatabase::class.java, "bitecoach.db")
            .openHelperFactory(factory)
            .addMigrations(BiteCoachDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
    }

    @Provides fun provideUserDao(db: BiteCoachDatabase)         = db.userDao()
    @Provides fun provideFamilyMemberDao(db: BiteCoachDatabase) = db.familyMemberDao()
    @Provides fun provideProductDao(db: BiteCoachDatabase)      = db.productDao()
    @Provides fun provideGroceryListDao(db: BiteCoachDatabase)  = db.groceryListDao()
    @Provides fun provideListItemDao(db: BiteCoachDatabase)     = db.listItemDao()
    @Provides fun providePriceDealDao(db: BiteCoachDatabase)    = db.priceDealDao()
    @Provides fun provideStoreUrlDao(db: BiteCoachDatabase)     = db.storeUrlDao()
}
