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
import com.bitecoach.domain.repository.UserRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/**
 * Runs once per week in the background (requires network + battery not low).
 *
 * The first execution is delayed to the next occurrence of the user-chosen
 * [DayOfWeek] + hour + minute. Subsequent executions repeat every 7 days,
 * keeping the job anchored to the same weekly slot.
 *
 * Reads the authenticated user's [postalCode] and [locale] from [UserRepository],
 * then calls the Cloud Function `getDeals` endpoint which queries the Flipp flyer
 * API and returns structured [PriceDealDto] objects for nearby stores.
 */
@HiltWorker
class PriceScrapeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val apiService: BiteCoachApiService,
    private val priceRepository: PriceRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val userId = authRepository.currentUserId() ?: return Result.failure()

        val user = userRepository.getUser(userId).firstOrNull() ?: return Result.failure()
        val postalCode = user.postalCode.trim()
        val locale     = user.locale.trim()

        if (postalCode.isBlank()) return Result.success()

        return try {
            val dtos   = apiService.getDeals(userId, postalCode, locale)
            val deals  = dtos.map { it.toDomain(userId) }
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

        /**
         * Enqueues (or replaces) the weekly price-check job anchored to the
         * given [dayOfWeek], [hour] (0–23), and [minute] (0–59).
         *
         * The initial delay is computed as the duration from now until the
         * **next** occurrence of that day+time. If the chosen moment is earlier
         * today (or exactly now), the first run is pushed to the same slot
         * next week so the job always fires in the future.
         *
         * [ExistingPeriodicWorkPolicy.REPLACE] ensures that if the user changes
         * the schedule, the old job is cancelled and replaced immediately.
         */
        fun schedule(
            context:   Context,
            dayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
            hour:      Int       = 8,
            minute:    Int       = 0,
        ) {
            val now    = LocalDateTime.now()
            // Advance to the target day+time in the current week.
            var target = now
                .with(TemporalAdjusters.nextOrSame(dayOfWeek))
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0)
            // If that moment is not strictly in the future, jump one week ahead.
            if (!target.isAfter(now)) {
                target = target.plusWeeks(1)
            }

            val delaySeconds = java.time.Duration.between(now, target).seconds

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<PriceScrapeWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
