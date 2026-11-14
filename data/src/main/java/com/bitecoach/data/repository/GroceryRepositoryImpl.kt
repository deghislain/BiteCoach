package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.GroceryListDao
import com.bitecoach.data.local.dao.ListItemDao
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.mapper.toDomain
import com.bitecoach.data.local.mapper.toEntity
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.repository.GroceryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject

class GroceryRepositoryImpl @Inject constructor(
    private val groceryListDao: GroceryListDao,
    private val listItemDao: ListItemDao,
) : GroceryRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun createList(list: GroceryList): Long =
        groceryListDao.insert(list.toEntity())

    override fun getAllLists(userId: String): Flow<List<GroceryList>> =
        groceryListDao.observeAll(userId).map { it.map { e -> e.toDomain() } }

    override suspend fun getListById(id: Long): GroceryList? =
        groceryListDao.findById(id)?.toDomain()

    override suspend fun addItemToList(item: ListItem) {
        listItemDao.insert(ListItemEntity(item.id, item.listId, item.product.id, item.qtyOrdered))
    }

    override suspend fun removeItemFromList(itemId: Long) {
        listItemDao.deleteById(itemId)
    }

    override suspend fun deleteList(listId: Long) {
        groceryListDao.deleteById(listId)
    }

    override fun getItemsForList(listId: Long): Flow<List<ListItem>> =
        listItemDao.observeItemsForList(listId).map { rows ->
            rows.map { row ->
                ListItem(
                    id         = row.itemId,
                    listId     = row.listId,
                    qtyOrdered = row.qtyOrdered,
                    product    = Product(
                        id             = row.productId,
                        userId         = row.userId,
                        name           = row.name,
                        description    = row.description,
                        price          = row.price,
                        storeName      = row.storeName,
                        quantity       = row.quantity,
                        nutritionFacts = row.nutritionJson?.let {
                            runCatching { json.decodeFromString<NutritionFacts>(it) }.getOrNull()
                        },
                        labelImagePath = row.labelImagePath,
                        createdAt      = row.createdAt,
                    ),
                )
            }
        }

    override fun getListsInRange(userId: String, fromEpoch: Long): Flow<List<GroceryList>> =
        groceryListDao.observeInRange(userId, fromEpoch).map { it.map { e -> e.toDomain() } }

    override fun observeListTotalPrice(listId: Long): Flow<Double> =
        listItemDao.observeTotalPrice(listId)
}
