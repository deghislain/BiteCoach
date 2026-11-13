package com.bitecoach.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.bitecoach.data.worker.PriceScrapeWorker
import com.bitecoach.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val authRepository: AuthRepository,
) : AndroidViewModel(application) {

    fun logout() {
        // NavController-driven logout is handled via AuthViewModel;
        // this is a convenience shortcut from Settings.
    }

    fun scheduleWeeklyScrape() {
        PriceScrapeWorker.schedule(getApplication())
    }
}
