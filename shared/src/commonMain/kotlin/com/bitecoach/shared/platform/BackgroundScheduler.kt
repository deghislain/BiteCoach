package com.bitecoach.shared.platform

/**
 * Platform-specific background task scheduler for the weekly price-scrape job.
 *
 * Android actual — `WorkManager.enqueueUniquePeriodicWork` (constraints: network
 *                  connected, battery not low, 7-day interval).
 * iOS actual     — `BGProcessingTaskRequest` registered with `BGTaskScheduler`
 *                  (requires `BGTaskSchedulerPermittedIdentifiers` in Info.plist).
 */
expect class BackgroundScheduler() {
    /** Enqueue (or keep existing) the weekly price-scrape periodic task. */
    fun schedulePriceScrape()

    /** Cancel the periodic task (call when user logs out). */
    fun cancelPriceScrape()
}
