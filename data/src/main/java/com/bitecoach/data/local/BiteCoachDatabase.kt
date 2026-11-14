package com.bitecoach.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bitecoach.data.local.dao.FamilyMemberDao
import com.bitecoach.data.local.dao.GroceryListDao
import com.bitecoach.data.local.dao.ListItemDao
import com.bitecoach.data.local.dao.PriceDealDao
import com.bitecoach.data.local.dao.ProductDao
import com.bitecoach.data.local.dao.StoreUrlDao
import com.bitecoach.data.local.dao.UserDao
import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.ProductFtsEntity
import com.bitecoach.data.local.entity.StoreUrlEntity
import com.bitecoach.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        FamilyMemberEntity::class,
        ProductEntity::class,
        ProductFtsEntity::class,
        GroceryListEntity::class,
        ListItemEntity::class,
        PriceDealEntity::class,
        StoreUrlEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class BiteCoachDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun productDao(): ProductDao
    abstract fun groceryListDao(): GroceryListDao
    abstract fun listItemDao(): ListItemDao
    abstract fun priceDealDao(): PriceDealDao
    abstract fun storeUrlDao(): StoreUrlDao

    companion object {
        /**
         * Migrates from v1 → v2:
         *  - Adds FTS4 virtual table `products_fts` backed by `products.name`.
         *  - Adds `store_urls` table for user-managed scraper targets.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // FTS4 content table linked to products.name
                db.execSQL("""
                    CREATE VIRTUAL TABLE IF NOT EXISTS `products_fts`
                    USING fts4(content=`products`, `name`)
                """.trimIndent())

                // Populate FTS index from existing rows
                db.execSQL("INSERT INTO products_fts(rowid, name) SELECT rowid, name FROM products")

                // Store URLs table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `store_urls` (
                        `storeUrlId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId`     TEXT    NOT NULL,
                        `storeName`  TEXT    NOT NULL,
                        `storeUrl`   TEXT    NOT NULL,
                        `createdAt`  INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_store_urls_userId` ON `store_urls` (`userId`)")
            }
        }
    }
}
