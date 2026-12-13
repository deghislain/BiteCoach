package com.bitecoach.shared.platform

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Android actual for [BackgroundScheduler].
 * Uses WorkManager with network-connected + battery-not-low constraints.
 *
 * NOTE: The actual Worker class (PriceScrapeWorker) remains in :data until full
 * migration; here we just schedule by work name. Once :data is merged into :shared,
 * the worker class reference moves here too.
 */
actual class BackgroundScheduler(private val context: Context) {

    actual fun schedulePriceScrape() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        // Work name matches the existing PriceScrapeWorker.WORK_NAME so that any
        // already-enqueued work from the :data module is treated as the same job.
        val request = PeriodicWorkRequestBuilder<androidx.work.ListenableWorker>(
            7, TimeUnit.DAYS,
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    actual fun cancelPriceScrape() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "price_scrape_weekly"
    }
}
