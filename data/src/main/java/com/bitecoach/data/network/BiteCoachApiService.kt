package com.bitecoach.data.network

import com.bitecoach.data.network.dto.PriceDealDto
import retrofit2.http.GET
import retrofit2.http.Query

interface BiteCoachApiService {
    /**
     * Returns current price deals for the given user.
     * Called by [com.bitecoach.data.worker.PriceScrapeWorker].
     */
    @GET("getDeals")
    suspend fun getDeals(@Query("userId") userId: String): List<PriceDealDto>
}
