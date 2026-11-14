package com.bitecoach.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.data.worker.PriceScrapeWorker
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(val loggedOut: Boolean = false)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val logoutUseCase: LogoutUseCase,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = SettingsUiState(loggedOut = true)
        }
    }

    fun scheduleWeeklyScrape() {
        PriceScrapeWorker.schedule(getApplication())
    }
}
