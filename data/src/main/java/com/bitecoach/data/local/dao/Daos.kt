package com.bitecoach.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

// ─────────────────────────────────────────────────────────────────────────────
// UserDao
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface UserDao {
    @Upsert
    suspend fun upsert(user: UserEntity)

    @Query("SELECT * FROM users WHERE userId = :userId")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("DELETE FROM users WHERE userId = :userId")
    suspend fun delete(userId: String)
}

// ─────────────────────────────────────────────────────────────────────────────
// FamilyMemberDao
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface FamilyMemberDao {
    @Upsert
    suspend fun upsertAll(members: List<FamilyMemberEntity>)

    @Query("SELECT * FROM family_members WHERE userId = :userId")
    fun observe(userId: String): Flow<List<FamilyMemberEntity>>

    @Query("DELETE FROM family_members WHERE userId = :userId")
    suspend fun deleteAll(userId: String)
}

// ─────────────────────────────────────────────────────────────────────────────
// ProductDao  — FTS5 autocomplete + standard CRUD
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface ProductDao {
    @Upsert
    suspend fun upsert(product: ProductEntity): Long

    @Query("SELECT * FROM products WHERE userId = :userId AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun search(userId: String, query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE productId = :id")
    suspend fun findById(id: Long): ProductEntity?
}

// ─────────────────────────────────────────────────────────────────────────────
// GroceryListDao
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface GroceryListDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(list: GroceryListEntity): Long

    @Query("SELECT * FROM grocery_lists WHERE userId = :userId ORDER BY createdDate DESC")
    fun observeAll(userId: String): Flow<List<GroceryListEntity>>

    @Query("SELECT * FROM grocery_lists WHERE listId = :id")
    suspend fun findById(id: Long): GroceryListEntity?

    @Query("SELECT * FROM grocery_lists WHERE userId = :userId AND createdDate >= :fromEpoch")
    fun observeInRange(userId: String, fromEpoch: Long): Flow<List<GroceryListEntity>>
}

// ─────────────────────────────────────────────────────────────────────────────
// ListItemDao
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface ListItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ListItemEntity)

    @Query("""
        SELECT li.*, p.*
        FROM list_items li
        INNER JOIN products p ON li.productId = p.productId
        WHERE li.listId = :listId
    """)
    fun observeItemsForList(listId: Long): Flow<List<ListItemWithProduct>>

    @Delete
    suspend fun delete(item: ListItemEntity)
}

/** Flat join result for a list item + its product. */
data class ListItemWithProduct(
    val itemId: Long,
    val listId: Long,
    val qtyOrdered: Int,
    // ProductEntity fields embedded via same column names:
    val productId: Long,
    val userId: String,
    val name: String,
    val description: String,
    val price: Double,
    val storeName: String,
    val quantity: String,
    val nutritionJson: String?,
    val labelImagePath: String?,
    val createdAt: Long,
)

// ─────────────────────────────────────────────────────────────────────────────
// PriceDealDao
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface PriceDealDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(deals: List<PriceDealEntity>)

    @Query("SELECT * FROM price_deals WHERE userId = :userId ORDER BY scrapedAt DESC")
    fun observeForUser(userId: String): Flow<List<PriceDealEntity>>

    @Query("SELECT * FROM price_deals WHERE userId = :userId AND productName = :productName ORDER BY dealPrice ASC")
    fun observeForProduct(userId: String, productName: String): Flow<List<PriceDealEntity>>
}
