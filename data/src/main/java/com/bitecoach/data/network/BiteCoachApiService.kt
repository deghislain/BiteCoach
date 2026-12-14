package com.bitecoach.data.network

import com.bitecoach.data.network.dto.PriceDealDto
import retrofit2.http.GET
import retrofit2.http.Query

interface BiteCoachApiService {
    /**
     * Returns current price deals for the given user by querying the Flipp flyer
     * API on the server side.
     *
     * Called by [com.bitecoach.data.worker.PriceScrapeWorker].
     *
     * @param userId     Firebase UID — used server-side for auth and rate-limiting.
     * @param postalCode Postal / ZIP code that locates the user's nearby stores.
     *                   Format varies by country: "H3B 1A1" (CA), "10001" (US),
     *                   "75001" (FR), "10115" (DE), etc.
     * @param locale     BCP-47 locale tag passed to the Flipp API.
     *                   Controls language and currency of returned deals.
     *                   e.g. "en-CA", "fr-CA", "en-US", "en-GB", "fr-FR".
     */
    @GET("getDeals")
    suspend fun getDeals(
        @Query("userId")     userId: String,
        @Query("postalCode") postalCode: String,
        @Query("locale")     locale: String,
    ): List<PriceDealDto>
}
