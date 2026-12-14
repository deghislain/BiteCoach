package com.bitecoach.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.DayOfWeek

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState       by viewModel.uiState.collectAsState()
    val savedPostal   by viewModel.savedPostalCode.collectAsState()
    val savedLocale   by viewModel.savedLocale.collectAsState()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLogout()
    }

    // Do NOT nest a second Scaffold here — the NavGraph already wraps the NavHost
    // in a Scaffold with a bottom nav bar on compact screens. A nested Scaffold
    // causes the outer bottom-bar inset to be reapplied, pushing touch targets
    // underneath the navigation bar and making buttons unresponsive.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Column(modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
        TopAppBar(
            title          = { Text("Settings") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
            },
            scrollBehavior = scrollBehavior,
        )
        LazyColumn(
            modifier            = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            contentPadding      = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Account section ───────────────────────────────────────────
            item {
                Text("Account", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick  = { viewModel.logout() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Log out") }
            }

            item { HorizontalDivider() }

            // ── Background jobs ───────────────────────────────────────────
            item {
                PriceCheckScheduleSection(
                    uiState    = uiState,
                    onDayChange    = viewModel::onScrapeDayChange,
                    onHourChange   = viewModel::onScrapeHourChange,
                    onMinuteChange = viewModel::onScrapeMinuteChange,
                    onSchedule     = viewModel::scheduleWeeklyScrape,
                )
            }

            item { HorizontalDivider() }

            // ── Flipp location settings ───────────────────────────────────
            item {
                FlippLocationSection(
                    savedPostalCode = savedPostal,
                    savedLocale     = savedLocale,
                    uiState         = uiState,
                    onSave          = { postal, locale ->
                        viewModel.saveLocationSettings(postal, locale)
                    },
                )
            }
        }
    }
}

// ── Price-check schedule section ─────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriceCheckScheduleSection(
    uiState:       SettingsUiState,
    onDayChange:    (DayOfWeek) -> Unit,
    onHourChange:   (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onSchedule:     () -> Unit,
) {
    var dayMenuOpen    by remember { mutableStateOf(false) }
    var hourMenuOpen   by remember { mutableStateOf(false) }
    var minuteMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier            = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Background price check", style = MaterialTheme.typography.titleMedium)
        Text(
            text  = "Choose the day and time you want BiteCoach to fetch the latest flyer deals. " +
                    "The check runs once a week when the device is connected to the internet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier            = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ── Day of week dropdown ──────────────────────────────────────
            ExposedDropdownMenuBox(
                expanded         = dayMenuOpen,
                onExpandedChange = { dayMenuOpen = it },
                modifier         = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value         = SettingsViewModel.dayLabel(uiState.scrapeDay),
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Day") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(dayMenuOpen) },
                    modifier      = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded         = dayMenuOpen,
                    onDismissRequest = { dayMenuOpen = false },
                ) {
                    SettingsViewModel.DAYS_OF_WEEK.forEach { day ->
                        DropdownMenuItem(
                            text    = { Text(SettingsViewModel.dayLabel(day)) },
                            onClick = { onDayChange(day); dayMenuOpen = false },
                            leadingIcon = if (day == uiState.scrapeDay) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null,
                        )
                    }
                }
            }

            // ── Hour dropdown ─────────────────────────────────────────────
            ExposedDropdownMenuBox(
                expanded         = hourMenuOpen,
                onExpandedChange = { hourMenuOpen = it },
                modifier         = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value         = "%02d".format(uiState.scrapeHour),
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Hour") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(hourMenuOpen) },
                    modifier      = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded         = hourMenuOpen,
                    onDismissRequest = { hourMenuOpen = false },
                ) {
                    (0..23).forEach { h ->
                        DropdownMenuItem(
                            text    = { Text("%02d:00".format(h)) },
                            onClick = { onHourChange(h); hourMenuOpen = false },
                            leadingIcon = if (h == uiState.scrapeHour) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null,
                        )
                    }
                }
            }

            // ── Minute dropdown ───────────────────────────────────────────
            ExposedDropdownMenuBox(
                expanded         = minuteMenuOpen,
                onExpandedChange = { minuteMenuOpen = it },
                modifier         = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value         = ":%02d".format(uiState.scrapeMinute),
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Minute") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(minuteMenuOpen) },
                    modifier      = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded         = minuteMenuOpen,
                    onDismissRequest = { minuteMenuOpen = false },
                ) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        DropdownMenuItem(
                            text    = { Text(":%02d".format(m)) },
                            onClick = { onMinuteChange(m); minuteMenuOpen = false },
                            leadingIcon = if (m == uiState.scrapeMinute) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null,
                        )
                    }
                }
            }
        }

        // ── Schedule button ───────────────────────────────────────────────
        Button(
            onClick  = onSchedule,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Schedule weekly price check") }

        if (uiState.scheduleSuccess) {
            Text(
                text  = "✓ Scheduled for ${SettingsViewModel.dayLabel(uiState.scrapeDay)}s " +
                        "at ${SettingsViewModel.formatTime(uiState.scrapeHour, uiState.scrapeMinute)}.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        uiState.scheduleError?.let { err ->
            Text(
                text  = err,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}


// ── Flipp location section ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlippLocationSection(
    savedPostalCode: String,
    savedLocale: String,
    uiState: SettingsUiState,
    onSave: (postalCode: String, locale: String) -> Unit,
) {
    var postalCode       by remember(savedPostalCode) { mutableStateOf(savedPostalCode) }
    var selectedLocale   by remember(savedLocale)     { mutableStateOf(savedLocale) }
    var localeMenuOpen   by remember { mutableStateOf(false) }

    Column(
        modifier            = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text  = "Location for price deals",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text  = "BiteCoach fetches weekly flyer deals from Flipp for stores near you. " +
                    "Enter your postal or ZIP code and pick your country / language.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ── Postal / ZIP code field ───────────────────────────────────────
        OutlinedTextField(
            value         = postalCode,
            onValueChange = { postalCode = it },
            label         = { Text("Postal / ZIP code") },
            placeholder   = { Text("e.g. H3B 1A1  ·  10001  ·  75001") },
            singleLine    = true,
            isError       = uiState.postalCodeError != null,
            supportingText = uiState.postalCodeError?.let { err -> { Text(err) } },
            modifier      = Modifier.fillMaxWidth(),
        )

        // ── Locale / country picker ───────────────────────────────────────
        ExposedDropdownMenuBox(
            expanded         = localeMenuOpen,
            onExpandedChange = { localeMenuOpen = it },
        ) {
            OutlinedTextField(
                value         = SettingsViewModel.LOCALE_DISPLAY_NAMES[selectedLocale] ?: selectedLocale,
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Country / Language") },
                trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(localeMenuOpen) },
                isError       = uiState.localeError != null,
                supportingText = uiState.localeError?.let { err -> { Text(err) } },
                modifier      = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded         = localeMenuOpen,
                onDismissRequest = { localeMenuOpen = false },
            ) {
                SettingsViewModel.SUPPORTED_LOCALES.forEach { locale ->
                    DropdownMenuItem(
                        text    = { Text(SettingsViewModel.LOCALE_DISPLAY_NAMES[locale] ?: locale) },
                        onClick = {
                            selectedLocale = locale
                            localeMenuOpen = false
                        },
                        leadingIcon = if (locale == selectedLocale) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                    )
                }
            }
        }

        // ── Save button ───────────────────────────────────────────────────
        Button(
            onClick  = { onSave(postalCode, selectedLocale) },
            modifier = Modifier.fillMaxWidth(),
            enabled  = postalCode.isNotBlank(),
        ) { Text("Save location settings") }

        if (uiState.saveSuccess) {
            Text(
                text  = "✓ Saved — your next weekly price check will use these settings.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
