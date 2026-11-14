package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.StoreUrlDao
import com.bitecoach.data.local.mapper.toDomain
import com.bitecoach.data.local.mapper.toEntity
import com.bitecoach.domain.model.StoreUrl
import com.bitecoach.domain.repository.StoreUrlRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoreUrlRepositoryImpl @Inject constructor(
    private val storeUrlDao: StoreUrlDao,
) : StoreUrlRepository {

    override suspend fun addStore(storeUrl: StoreUrl): Long =
        storeUrlDao.insert(storeUrl.toEntity())

    override fun getStoresForUser(userId: String): Flow<List<StoreUrl>> =
        storeUrlDao.observeForUser(userId).map { it.map { e -> e.toDomain() } }

    override suspend fun removeStore(storeUrlId: Long) {
        storeUrlDao.deleteById(storeUrlId)
    }
}
