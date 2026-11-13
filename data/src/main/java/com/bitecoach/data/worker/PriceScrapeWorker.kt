package com.bitecoach.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bitecoach.data.network.BiteCoachApiService
import com.bitecoach.data.network.dto.PriceDealDto
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.PriceRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Runs once per week in the background (requires network + battery not low).
 * Fetches current price deals from the Cloud Function and persists them locally.
 */
@HiltWorker
class PriceScrapeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val apiService: BiteCoachApiService,
    private val priceRepository: PriceRepository,
    private val authRepository: AuthRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val userId = authRepository.currentUserId() ?: return Result.failure()

        return try {
            val dtos = apiService.getDeals(userId)
            val deals = dtos.map { it.toDomain(userId) }
            priceRepository.upsertDeals(deals)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private fun PriceDealDto.toDomain(userId: String) = PriceDeal(
        userId        = userId,
        productName   = productName,
        storeName     = storeName,
        originalPrice = originalPrice,
        dealPrice     = dealPrice,
        scrapedAt     = scrapedAt,
    )

    companion object {
        private const val WORK_NAME   = "price_scrape_weekly"
        private const val MAX_RETRIES = 3

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<PriceScrapeWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
