package com.bitecoach.shared.platform

import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTaskScheduler

/**
 * iOS actual for [BackgroundScheduler].
 *
 * Uses `BGProcessingTaskRequest` for the weekly price-scrape background task.
 *
 * Prerequisites (Info.plist — Phase M6.2):
 *   - Add `BGTaskSchedulerPermittedIdentifiers` key with value
 *     `["com.bitecoach.app.price-scrape"]`
 *   - Add `fetch` and `processing` to `UIBackgroundModes`
 *
 * The app delegate (or `@main` struct) must call `schedulePriceScrape()` on
 * every cold launch (after app registers the handler) so the system can
 * reschedule the task after it runs.
 */
actual class BackgroundScheduler {

    actual fun schedulePriceScrape() {
        val request = BGProcessingTaskRequest(TASK_ID).apply {
            requiresNetworkConnectivity = true
            requiresExternalPower       = false
        }
        BGTaskScheduler.sharedScheduler.submitTaskRequest(request, null)
    }

    actual fun cancelPriceScrape() {
        BGTaskScheduler.sharedScheduler.cancelTaskRequestWithIdentifier(TASK_ID)
    }

    private companion object {
        const val TASK_ID = "com.bitecoach.app.price-scrape"
    }
}
