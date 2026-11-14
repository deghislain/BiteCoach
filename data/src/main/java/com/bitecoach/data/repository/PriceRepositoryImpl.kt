package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.PriceDealDao
import com.bitecoach.data.local.mapper.toDomain
import com.bitecoach.data.local.mapper.toEntity
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.repository.PriceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PriceRepositoryImpl @Inject constructor(
    private val priceDealDao: PriceDealDao,
) : PriceRepository {

    override suspend fun upsertDeals(deals: List<PriceDeal>) {
        priceDealDao.insertAll(deals.map { it.toEntity() })
    }

    override fun getDealsForUser(userId: String): Flow<List<PriceDeal>> =
        priceDealDao.observeForUser(userId).map { it.map { e -> e.toDomain() } }

    override fun getDealsForProduct(userId: String, productName: String): Flow<List<PriceDeal>> =
        priceDealDao.observeForProduct(userId, productName).map { it.map { e -> e.toDomain() } }

    override suspend fun purgeOlderThan(userId: String, beforeEpoch: Long) {
        priceDealDao.purgeOlderThan(userId, beforeEpoch)
    }
}
