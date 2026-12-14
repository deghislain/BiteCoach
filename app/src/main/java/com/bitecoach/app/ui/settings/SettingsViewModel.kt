package com.bitecoach.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.core.common.InputSanitizer
import com.bitecoach.data.worker.PriceScrapeWorker
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.UserRepository
import com.bitecoach.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

data class SettingsUiState(
    val loggedOut: Boolean        = false,
    val postalCodeError: String?  = null,
    val localeError: String?      = null,
    val saveSuccess: Boolean      = false,
    val scheduleSuccess: Boolean  = false,
    val scheduleError: String?    = null,
    // ── Schedule picker state ──────────────────────────────────────────────
    /** Day of week the user wants the weekly check to run. */
    val scrapeDay:    DayOfWeek   = DayOfWeek.MONDAY,
    /** Hour (0–23) of the day. */
    val scrapeHour:   Int         = 8,
    /** Minute (0–59) within the hour. */
    val scrapeMinute: Int         = 0,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val logoutUseCase: LogoutUseCase,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : AndroidViewModel(application) {

    private val userId get() = authRepository.currentUserId() ?: ""

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /**
     * Current saved postal code, exposed for pre-filling the Settings field.
     * Emits an empty string until the user record is loaded.
     */
    val savedPostalCode: StateFlow<String> =
        userRepository.getUser(userId)
            .filterNotNull()
            .map { it.postalCode }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    /**
     * Current saved locale, exposed for pre-selecting the locale picker.
     * Defaults to "en-CA" until the user record is loaded.
     */
    val savedLocale: StateFlow<String> =
        userRepository.getUser(userId)
            .filterNotNull()
            .map { it.locale }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "en-CA")

    init {
        // Pre-fill the schedule pickers from the persisted user record as soon as
        // the ViewModel is created, so the UI reflects what was last saved.
        viewModelScope.launch {
            userRepository.getUser(userId).firstOrNull()?.let { user ->
                _uiState.value = _uiState.value.copy(
                    scrapeDay    = java.time.DayOfWeek.of(user.scrapeDayOfWeek),
                    scrapeHour   = user.scrapeHour,
                    scrapeMinute = user.scrapeMinute,
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = SettingsUiState(loggedOut = true)
        }
    }

    fun onScrapeDayChange(day: DayOfWeek) {
        _uiState.value = _uiState.value.copy(scrapeDay = day, scheduleSuccess = false, scheduleError = null)
    }

    fun onScrapeHourChange(hour: Int) {
        _uiState.value = _uiState.value.copy(scrapeHour = hour, scheduleSuccess = false, scheduleError = null)
    }

    fun onScrapeMinuteChange(minute: Int) {
        _uiState.value = _uiState.value.copy(scrapeMinute = minute, scheduleSuccess = false, scheduleError = null)
    }

    fun scheduleWeeklyScrape() {
        val state = _uiState.value
        _uiState.value = state.copy(scheduleSuccess = false, scheduleError = null)
        try {
            PriceScrapeWorker.schedule(
                context   = getApplication(),
                dayOfWeek = state.scrapeDay,
                hour      = state.scrapeHour,
                minute    = state.scrapeMinute,
            )
            // Persist the chosen schedule so pickers survive restart.
            viewModelScope.launch {
                runCatching {
                    val current = userRepository.getUser(userId).firstOrNull()
                    val updated = current?.copy(
                        scrapeDayOfWeek = state.scrapeDay.value,
                        scrapeHour      = state.scrapeHour,
                        scrapeMinute    = state.scrapeMinute,
                    ) ?: User(
                        id              = userId,
                        email           = authRepository.currentUserEmail() ?: "",
                        name            = "",
                        age             = 0,
                        weightKg        = 0.0,
                        scrapeDayOfWeek = state.scrapeDay.value,
                        scrapeHour      = state.scrapeHour,
                        scrapeMinute    = state.scrapeMinute,
                    )
                    userRepository.saveUser(updated)
                }
            }
            _uiState.value = _uiState.value.copy(scheduleSuccess = true)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(scheduleError = "Could not schedule: ${e.message}")
        }
    }

    /**
     * Validates and persists the user's postal code and locale.
     *
     * Validation rules:
     *  - [postalCode] is stripped of leading/trailing whitespace and must not be blank.
     *  - [locale] must be one of the [SUPPORTED_LOCALES] BCP-47 tags.
     *
     * Adding a new country requires only adding its BCP-47 tag to [SUPPORTED_LOCALES].
     */
    fun saveLocationSettings(postalCode: String, locale: String) {
        val trimmedCode   = postalCode.trim()
        val trimmedLocale = locale.trim()

        // Reset any previous success banner so the button is clearly actionable again.
        _uiState.value = _uiState.value.copy(saveSuccess = false, postalCodeError = null, localeError = null)

        if (trimmedCode.isBlank()) {
            _uiState.value = _uiState.value.copy(
                postalCodeError = "Postal / ZIP code must not be empty.",
                saveSuccess     = false,
            )
            return
        }
        val safeCode = InputSanitizer.sanitize(trimmedCode, MAX_POSTAL_CODE_LENGTH)
        if (safeCode.isBlank()) {
            _uiState.value = _uiState.value.copy(
                postalCodeError = "Invalid postal / ZIP code.",
                saveSuccess     = false,
            )
            return
        }
        if (trimmedLocale !in SUPPORTED_LOCALES) {
            _uiState.value = _uiState.value.copy(
                localeError = "Unsupported locale. Please select one from the list.",
                saveSuccess = false,
            )
            return
        }

        viewModelScope.launch {
            runCatching {
                // getUser emits null when no profile row exists yet (user hasn't
                // visited the Profile screen). Upsert a stub so the postal code
                // is persisted regardless.
                val current = userRepository.getUser(userId).firstOrNull()
                val updated = current?.copy(postalCode = safeCode, locale = trimmedLocale)
                    ?: User(
                        id         = userId,
                        email      = authRepository.currentUserEmail() ?: "",
                        name       = "",
                        age        = 0,
                        weightKg   = 0.0,
                        postalCode = safeCode,
                        locale     = trimmedLocale,
                    )
                userRepository.saveUser(updated)
                _uiState.value = _uiState.value.copy(
                    postalCodeError = null,
                    localeError     = null,
                    saveSuccess     = true,
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    postalCodeError = "Could not save: ${e.message}",
                    saveSuccess     = false,
                )
            }
        }
    }

    companion object {
        /** Max characters accepted for a postal / ZIP code input. */
        const val MAX_POSTAL_CODE_LENGTH = 10

        /** All days of the week in ISO order for the UI picker. */
        val DAYS_OF_WEEK: List<DayOfWeek> = DayOfWeek.entries.toList()

        /** Short display label for each day shown in the picker. */
        fun dayLabel(day: DayOfWeek): String = day.name
            .lowercase()
            .replaceFirstChar { it.uppercase() }   // "MONDAY" → "Monday"

        /** Formats hour + minute as "HH:MM" for the confirmed-schedule banner. */
        fun formatTime(hour: Int, minute: Int): String =
            "%02d:%02d".format(hour, minute)

        /**
         * BCP-47 locale tags supported by the Flipp flyer API integration.
         *
         * To add a new country / language:
         *   1. Add its BCP-47 tag here.
         *   2. Update [LOCALE_DISPLAY_NAMES] with a user-facing label.
         *   3. No other code change is required — the Cloud Function passes the
         *      tag directly to the Flipp `locale` query parameter.
         */
        val SUPPORTED_LOCALES: Set<String> = linkedSetOf(
            "en-CA",   // Canada — English
            "fr-CA",   // Canada — French
            "en-US",   // United States — English  (planned)
            "en-GB",   // United Kingdom — English (planned)
            "fr-FR",   // France — French           (planned)
            "de-DE",   // Germany — German          (planned)
            "nl-NL",   // Netherlands — Dutch       (planned)
        )

        /** Human-readable label for each supported locale, used in the UI picker. */
        val LOCALE_DISPLAY_NAMES: Map<String, String> = mapOf(
            "en-CA" to "🇨🇦 Canada (English)",
            "fr-CA" to "🇨🇦 Canada (Français)",
            "en-US" to "🇺🇸 United States",
            "en-GB" to "🇬🇧 United Kingdom",
            "fr-FR" to "🇫🇷 France",
            "de-DE" to "🇩🇪 Germany",
            "nl-NL" to "🇳🇱 Netherlands",
        )
    }
}
