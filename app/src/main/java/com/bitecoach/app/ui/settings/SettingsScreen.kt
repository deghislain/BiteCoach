package com.bitecoach.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Account", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick  = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Log out") }

            HorizontalDivider()
            Text("Background jobs", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick  = { viewModel.scheduleWeeklyScrape() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Schedule weekly price check") }
        }
    }
}
