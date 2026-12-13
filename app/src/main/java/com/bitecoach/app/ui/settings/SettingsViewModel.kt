package com.bitecoach.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.core.common.InputSanitizer
import com.bitecoach.data.worker.PriceScrapeWorker
import com.bitecoach.domain.model.StoreUrl
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.StoreUrlRepository
import com.bitecoach.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val loggedOut: Boolean  = false,
    val addStoreError: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val logoutUseCase: LogoutUseCase,
    private val storeUrlRepository: StoreUrlRepository,
    private val authRepository: AuthRepository,
) : AndroidViewModel(application) {

    private val userId get() = authRepository.currentUserId() ?: ""

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** Reactive list of stores the user has added for price scraping. */
    val storeUrls: StateFlow<List<StoreUrl>> =
        storeUrlRepository.getStoresForUser(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = SettingsUiState(loggedOut = true)
        }
    }

    fun scheduleWeeklyScrape() {
        PriceScrapeWorker.schedule(getApplication())
    }

    fun addStore(storeName: String, storeUrl: String) {
        // Validate URL client-side before persisting; this is also checked on the
        // Cloud Function side, but we reject bad input early. (OWASP M4 / SSRF guard)
        val safeUrl = InputSanitizer.sanitizeHttpsUrl(storeUrl)
        if (safeUrl == null) {
            _uiState.value = _uiState.value.copy(
                addStoreError = "URL must be a valid https:// address with a public hostname."
            )
            return
        }
        val safeName = InputSanitizer.sanitize(storeName, InputSanitizer.MAX_STORE_NAME_LENGTH)
        if (safeName.isBlank()) {
            _uiState.value = _uiState.value.copy(addStoreError = "Store name must not be empty.")
            return
        }
        viewModelScope.launch {
            runCatching {
                storeUrlRepository.addStore(
                    StoreUrl(userId = userId, storeName = safeName, storeUrl = safeUrl)
                )
                _uiState.value = _uiState.value.copy(addStoreError = null)
            }
        }
    }

    fun removeStore(storeUrlId: Long) {
        viewModelScope.launch {
            runCatching { storeUrlRepository.removeStore(storeUrlId) }
        }
    }
}
