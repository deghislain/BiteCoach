package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.ProductDao
import com.bitecoach.data.local.mapper.toDomain
import com.bitecoach.data.local.mapper.toEntity
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
) : ProductRepository {

    override suspend fun upsertProduct(product: Product) {
        productDao.upsert(product.toEntity())
    }

    /**
     * Uses FTS4 for queries of 2+ characters, falls back to LIKE for shorter
     * queries and as a defensive measure.
     */
    override fun searchProducts(userId: String, query: String): Flow<List<Product>> =
        if (query.length >= 2) {
            productDao.searchFts(userId, query).map { it.map { e -> e.toDomain() } }
        } else {
            productDao.searchLike(userId, query).map { it.map { e -> e.toDomain() } }
        }

    override fun getAllProducts(userId: String): Flow<List<Product>> =
        productDao.observeAll(userId).map { it.map { e -> e.toDomain() } }

    override suspend fun getProductById(id: Long): Product? =
        productDao.findById(id)?.toDomain()
}
