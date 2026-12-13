package com.bitecoach.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.bitecoach.app.security.IntegrityChecker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Application entry point.
 * Hilt generates the DI component here.
 * WorkManager is initialised manually so Hilt can inject into Workers.
 */
@HiltAndroidApp
class BiteCoachApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        // Warm up the Play Integrity token provider so the first real request
        // is fast. Non-fatal if Play Store is unavailable (e.g. debug builds).
        // The cloud project number is read from BuildConfig; set it in
        // local.properties as PLAY_CLOUD_PROJECT_NUMBER=<your-number>. (OWASP M7)
        GlobalScope.launch {
            IntegrityChecker.warmUp(this@BiteCoachApplication, BuildConfig.PLAY_CLOUD_PROJECT_NUMBER)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
