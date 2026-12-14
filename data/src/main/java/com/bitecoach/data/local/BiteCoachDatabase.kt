package com.bitecoach.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bitecoach.data.local.dao.ChatMessageDao
import com.bitecoach.data.local.dao.FamilyMemberDao
import com.bitecoach.data.local.dao.GroceryListDao
import com.bitecoach.data.local.dao.ListItemDao
import com.bitecoach.data.local.dao.PriceDealDao
import com.bitecoach.data.local.dao.ProductDao
import com.bitecoach.data.local.dao.UserDao
import com.bitecoach.data.local.entity.ChatMessageEntity
import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.ProductFtsEntity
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
        ChatMessageEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class BiteCoachDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun productDao(): ProductDao
    abstract fun groceryListDao(): GroceryListDao
    abstract fun listItemDao(): ListItemDao
    abstract fun priceDealDao(): PriceDealDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        /**
         * Migrates from v1 → v2:
         *  - Adds FTS4 virtual table `products_fts` backed by `products.name`.
         *  - Adds `store_urls` table for user-managed scraper targets.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE VIRTUAL TABLE IF NOT EXISTS `products_fts`
                    USING fts4(content=`products`, `name`)
                """.trimIndent())
                db.execSQL("INSERT INTO products_fts(rowid, name) SELECT rowid, name FROM products")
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

        /**
         * Migrates from v2 → v3:
         *  - Adds `chat_messages` table for persistent coach conversation memory.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id`        INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId`    TEXT    NOT NULL,
                        `role`      TEXT    NOT NULL,
                        `content`   TEXT    NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_userId`    ON `chat_messages` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_timestamp` ON `chat_messages` (`timestamp`)")
            }
        }

        /**
         * Migrates from v3 → v4 (Flipp flyer integration):
         *  - Drops `store_urls` table (replaced by per-user postal code + locale).
         *  - Adds `postalCode` column to `users` (default '' — user fills in Settings).
         *  - Adds `locale` column to `users`     (default 'en-CA' — Canada English).
         *
         * The locale value drives the Flipp API `locale` parameter and is intentionally
         * designed to be extensible: future values include "en-US", "en-GB", "fr-FR",
         * "de-DE", "nl-NL", etc.  No code change is needed to support a new locale —
         * only the allowed-values list in the UI needs updating.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `store_urls`")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `postalCode` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `locale`     TEXT NOT NULL DEFAULT 'en-CA'")
            }
        }

        /**
         * Migrates from v4 → v5 (persisted price-check schedule):
         *  - Adds `scrapeDayOfWeek` (1=Mon … 7=Sun, default 1).
         *  - Adds `scrapeHour`      (0–23, default 8).
         *  - Adds `scrapeMinute`    (0/15/30/45, default 0).
         *
         * Existing users will have their schedule initialised to Monday 08:00
         * which matches the previous hard-coded default.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `scrapeDayOfWeek` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `scrapeHour`      INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `scrapeMinute`    INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
