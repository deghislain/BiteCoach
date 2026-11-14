package com.bitecoach.domain.repository

import com.bitecoach.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** Returns Firebase UID on success, throws on failure. */
    suspend fun login(email: String, password: String): String
    suspend fun register(email: String, password: String): String
    suspend fun logout()
    fun currentUserId(): String?
    fun currentUserEmail(): String?
    fun isLoggedIn(): Boolean
}

interface UserRepository {
    suspend fun saveUser(user: User)
    fun getUser(userId: String): Flow<User?>
    suspend fun deleteUser(userId: String)
}

interface ProductRepository {
    suspend fun upsertProduct(product: com.bitecoach.domain.model.Product)
    fun searchProducts(userId: String, query: String): Flow<List<com.bitecoach.domain.model.Product>>
    fun getAllProducts(userId: String): Flow<List<com.bitecoach.domain.model.Product>>
    suspend fun getProductById(id: Long): com.bitecoach.domain.model.Product?
}

interface GroceryRepository {
    suspend fun createList(list: com.bitecoach.domain.model.GroceryList): Long
    fun getAllLists(userId: String): Flow<List<com.bitecoach.domain.model.GroceryList>>
    suspend fun getListById(id: Long): com.bitecoach.domain.model.GroceryList?
    suspend fun addItemToList(item: com.bitecoach.domain.model.ListItem)
    suspend fun removeItemFromList(itemId: Long)
    fun getItemsForList(listId: Long): Flow<List<com.bitecoach.domain.model.ListItem>>
    fun getListsInRange(userId: String, fromEpoch: Long): Flow<List<com.bitecoach.domain.model.GroceryList>>
    /** Reactive total price (sum of price × quantity) for all items in a list. */
    fun observeListTotalPrice(listId: Long): Flow<Double>
    suspend fun deleteList(listId: Long)
}

interface PriceRepository {
    suspend fun upsertDeals(deals: List<com.bitecoach.domain.model.PriceDeal>)
    fun getDealsForUser(userId: String): Flow<List<com.bitecoach.domain.model.PriceDeal>>
    fun getDealsForProduct(userId: String, productName: String): Flow<List<com.bitecoach.domain.model.PriceDeal>>
    /** Remove deals scraped before [beforeEpoch] to keep the table bounded. */
    suspend fun purgeOlderThan(userId: String, beforeEpoch: Long)
}
