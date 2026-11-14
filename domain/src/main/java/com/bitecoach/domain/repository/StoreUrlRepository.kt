package com.bitecoach.domain.repository

import com.bitecoach.domain.model.StoreUrl
import kotlinx.coroutines.flow.Flow

/**
 * Manages the user's list of store URLs that the Cloud Function scraper targets.
 */
interface StoreUrlRepository {
    suspend fun addStore(storeUrl: StoreUrl): Long
    fun getStoresForUser(userId: String): Flow<List<StoreUrl>>
    suspend fun removeStore(storeUrlId: Long)
}
