package com.bitecoach.data.local.entity

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────────────────────────────────────
// UserEntity
// ─────────────────────────────────────────────────────────────────────────────
@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey                              val userId: String,
    val email: String,
    val name: String,
    val age: Int,
    val weightKg: Double,
    val weightUnit: String    = "kg",
    val illnesses: String     = "",       // comma-separated
    val dietGoal: String      = "EAT_HEALTHIER",
    /**
     * Postal / ZIP code for the Flipp flyer API.
     * Format: "H3B 1A1" (CA), "10001" (US), "75001" (FR), etc.
     */
    val postalCode: String    = "",
    /**
     * BCP-47 locale for the Flipp API `locale` parameter.
     * e.g. "en-CA", "fr-CA", "en-US", "en-GB", "fr-FR".
     * Defaults to "en-CA" so existing rows remain valid after migration.
     */
    val locale: String        = "en-CA",
    /** ISO day-of-week (1=Mon … 7=Sun) for the weekly Flipp price check. */
    val scrapeDayOfWeek: Int  = 1,
    /** Hour (0–23) for the weekly price check. */
    val scrapeHour: Int       = 8,
    /** Minute (0, 15, 30, or 45) for the weekly price check. */
    val scrapeMinute: Int     = 0,
)

// ─────────────────────────────────────────────────────────────────────────────
// FamilyMemberEntity
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName = "family_members",
    foreignKeys = [ForeignKey(
        entity        = UserEntity::class,
        parentColumns = ["userId"],
        childColumns  = ["userId"],
        onDelete      = ForeignKey.CASCADE,
    )],
    indices = [Index("userId")],
)
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val name: String,
    val age: Int,
    val weightKg: Double,
)

// ─────────────────────────────────────────────────────────────────────────────
// ProductEntity  (FTS5 companion table created separately)
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName = "products",
    indices   = [Index("userId")],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val productId: Long = 0,
    val userId: String,
    val name: String,
    val description: String     = "",
    val price: Double,
    val storeName: String,
    val quantity: String,
    val nutritionJson: String?  = null,  // serialised NutritionFacts
    val labelImagePath: String? = null,
    val createdAt: Long         = System.currentTimeMillis(),
)

// ─────────────────────────────────────────────────────────────────────────────
// GroceryListEntity
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName  = "grocery_lists",
    indices    = [Index("userId")],
)
data class GroceryListEntity(
    @PrimaryKey(autoGenerate = true) val listId: Long = 0,
    val userId: String,
    val name: String,
    val createdDate: Long,
)

// ─────────────────────────────────────────────────────────────────────────────
// ListItemEntity
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName = "list_items",
    foreignKeys = [
        ForeignKey(GroceryListEntity::class, ["listId"],    ["listId"],    ForeignKey.CASCADE),
        ForeignKey(ProductEntity::class,     ["productId"], ["productId"], ForeignKey.RESTRICT),
    ],
    indices = [Index("listId"), Index("productId")],
)
data class ListItemEntity(
    @PrimaryKey(autoGenerate = true) val itemId: Long = 0,
    val listId: Long,
    val productId: Long,
    val qtyOrdered: Int = 1,
)

// ─────────────────────────────────────────────────────────────────────────────
// ProductFtsEntity  — FTS4 virtual table mirroring product names for autocomplete
// Room only supports @Fts4; FTS5 is used in raw SQLite but Room's @Fts4 annotation
// targets the same MATCH syntax and is the recommended approach until Room adds @Fts5.
// ─────────────────────────────────────────────────────────────────────────────
@Entity(tableName = "products_fts")
@Fts4(contentEntity = ProductEntity::class)
data class ProductFtsEntity(
    val name: String,
)

// ─────────────────────────────────────────────────────────────────────────────
// ChatMessageEntity  — persistent coach conversation history
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName = "chat_messages",
    indices   = [Index("userId"), Index("timestamp")],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Firebase UID of the owning user. */
    val userId: String,
    /** "user" or "assistant" — mirrors Groq role names. */
    val role: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
)

// ─────────────────────────────────────────────────────────────────────────────
// PriceDealEntity
// ─────────────────────────────────────────────────────────────────────────────
@Entity(
    tableName = "price_deals",
    indices   = [Index("userId"), Index("productName")],
)
data class PriceDealEntity(
    @PrimaryKey(autoGenerate = true) val dealId: Long = 0,
    val userId: String,
    val productName: String,
    val storeName: String,
    val originalPrice: Double,
    val dealPrice: Double,
    val scrapedAt: Long = System.currentTimeMillis(),
)
