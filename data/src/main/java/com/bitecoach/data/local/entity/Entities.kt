package com.bitecoach.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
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
