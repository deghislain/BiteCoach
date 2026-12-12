package com.bitecoach.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.bitecoach.data.local.entity.ChatMessageEntity
import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.StoreUrlEntity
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
// ProductDao  — FTS4-backed autocomplete + standard CRUD
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface ProductDao {
    @Upsert
    suspend fun upsert(product: ProductEntity): Long

    /**
     * FTS full-text search using the products_fts virtual table.
     * Appends '*' so partial prefixes match (e.g. "app" matches "apple").
     */
    @Query("""
        SELECT p.* FROM products p
        INNER JOIN products_fts fts ON p.rowid = fts.rowid
        WHERE fts.name MATCH :query || '*'
          AND p.userId = :userId
        ORDER BY p.name ASC
        LIMIT 20
    """)
    fun searchFts(userId: String, query: String): Flow<List<ProductEntity>>

    /**
     * Fallback LIKE search used when query is too short for FTS (< 2 chars)
     * or as a safety net on devices with restricted SQLite builds.
     */
    @Query("SELECT * FROM products WHERE userId = :userId AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchLike(userId: String, query: String): Flow<List<ProductEntity>>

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

    @Query("DELETE FROM grocery_lists WHERE listId = :listId")
    suspend fun deleteById(listId: Long)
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

    @Query("DELETE FROM list_items WHERE itemId = :itemId")
    suspend fun deleteById(itemId: Long)

    @Delete
    suspend fun delete(item: ListItemEntity)

    /** Sum of price × quantity for all items in a list. */
    @Query("""
        SELECT COALESCE(SUM(p.price * li.qtyOrdered), 0.0)
        FROM list_items li
        INNER JOIN products p ON li.productId = p.productId
        WHERE li.listId = :listId
    """)
    fun observeTotalPrice(listId: Long): Flow<Double>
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

    /** Delete deals older than [beforeEpoch] to prevent unbounded growth. */
    @Query("DELETE FROM price_deals WHERE userId = :userId AND scrapedAt < :beforeEpoch")
    suspend fun purgeOlderThan(userId: String, beforeEpoch: Long)
}

// ─────────────────────────────────────────────────────────────────────────────
// StoreUrlDao  — CRUD for user-managed store URLs (Phase 5.9)
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface StoreUrlDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(storeUrl: StoreUrlEntity): Long

    @Query("SELECT * FROM store_urls WHERE userId = :userId ORDER BY storeName ASC")
    fun observeForUser(userId: String): Flow<List<StoreUrlEntity>>

    @Query("DELETE FROM store_urls WHERE storeUrlId = :id")
    suspend fun deleteById(id: Long)
}

// ─────────────────────────────────────────────────────────────────────────────
// ChatMessageDao  — persistent coach conversation memory
// ─────────────────────────────────────────────────────────────────────────────
@Dao
interface ChatMessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    /**
     * Returns the most recent [limit] messages for [userId] in chronological
     * order (oldest first) — ready to pass directly to Groq as the conversation
     * history array.
     */
    @Query("""
        SELECT * FROM (
            SELECT * FROM chat_messages
            WHERE userId = :userId
            ORDER BY timestamp DESC
            LIMIT :limit
        ) ORDER BY timestamp ASC
    """)
    suspend fun getRecent(userId: String, limit: Int): List<ChatMessageEntity>

    /** Full history as a reactive Flow — drives the UI chat transcript. */
    @Query("SELECT * FROM chat_messages WHERE userId = :userId ORDER BY timestamp ASC")
    fun observeAll(userId: String): Flow<List<ChatMessageEntity>>

    /** Total message count — used to decide when to trigger summarisation. */
    @Query("SELECT COUNT(*) FROM chat_messages WHERE userId = :userId")
    suspend fun countForUser(userId: String): Int

    /**
     * Deletes the oldest [keepCount] messages beyond [keepCount] rows,
     * keeping the conversation table bounded.
     * Called when count exceeds [HARD_LIMIT] to prevent unbounded DB growth.
     */
    @Query("""
        DELETE FROM chat_messages
        WHERE userId = :userId
          AND id NOT IN (
              SELECT id FROM chat_messages
              WHERE userId = :userId
              ORDER BY timestamp DESC
              LIMIT :keepCount
          )
    """)
    suspend fun trimToNewest(userId: String, keepCount: Int)

    /** Wipe all messages for a user (e.g. on account deletion or logout). */
    @Query("DELETE FROM chat_messages WHERE userId = :userId")
    suspend fun deleteAll(userId: String)
}
