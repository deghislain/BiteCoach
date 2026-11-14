package com.bitecoach.app.ui.recommendations

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.model.RecommendationType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationsScreen(
    listId: Long,
    onBack: () -> Unit,
    viewModel: RecommendationsViewModel = hiltViewModel(),
) {
    val recommendations by viewModel.recommendations.collectAsState()
    val isLoading       by viewModel.isLoading.collectAsState()

    LaunchedEffect(listId) { viewModel.load(listId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Suggestions") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                if (recommendations.isEmpty()) {
                    item {
                        ListItem(headlineContent = { Text("No suggestions yet. Keep building your lists!") })
                    }
                }
                items(recommendations) { rec ->
                    RecommendationCard(rec)
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(rec: Recommendation) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = when (rec.type) {
                    RecommendationType.DIET  -> Icons.Default.Restaurant
                    RecommendationType.PRICE -> Icons.Default.MonetizationOn
                },
                contentDescription = null,
                tint = when (rec.type) {
                    RecommendationType.DIET  -> MaterialTheme.colorScheme.primary
                    RecommendationType.PRICE -> MaterialTheme.colorScheme.tertiary
                },
            )
            Column {
                Text(rec.title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(rec.body, style = MaterialTheme.typography.bodySmall)
                rec.saving?.let {
                    Spacer(Modifier.height(4.dp))
                    Text("Save €${"%.2f".format(it)}", color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
