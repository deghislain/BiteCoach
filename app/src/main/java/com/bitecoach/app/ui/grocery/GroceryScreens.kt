package com.bitecoach.app.ui.grocery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroceryListsScreen(
    onCreateList: () -> Unit,
    onOpenList: (Long) -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    viewModel: GroceryViewModel = hiltViewModel(),
) {
    val lists by viewModel.lists.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Grocery Lists") },
                actions = {
                    IconButton(onClick = onProfile)  { Icon(Icons.Default.AccountCircle, "Profile") }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateList) {
                Icon(Icons.Default.Add, contentDescription = "New list")
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
            items(lists, key = { it.id }) { list ->
                GroceryListItem(list = list, onClick = { onOpenList(list.id) })
            }
        }
    }
}

@Composable
private fun GroceryListItem(list: GroceryList, onClick: () -> Unit) {
    val fmt  = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    ListItem(
        headlineContent   = { Text(list.name) },
        supportingContent = { Text(fmt.format(Date(list.createdDate))) },
        modifier          = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListScreen(
    onCreated: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: GroceryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.createState.collectAsState()

    LaunchedEffect(uiState.createdListId) {
        uiState.createdListId?.let { onCreated(it) }
    }

    var name by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("New grocery list") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value         = name,
                onValueChange = { name = it },
                label         = { Text("List name") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
            )
            Text("Date: ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())}")

            Button(
                onClick  = { viewModel.createList(name) },
                modifier = Modifier.fillMaxWidth(),
                enabled  = name.isNotBlank() && !uiState.isLoading,
            ) {
                if (uiState.isLoading) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Create list")
            }

            uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    listId: Long,
    onAddProduct: () -> Unit,
    onRecommend: () -> Unit,
    onBack: () -> Unit,
    viewModel: GroceryViewModel = hiltViewModel(),
) {
    val items      by viewModel.itemsForList(listId).collectAsState(initial = emptyList())
    val deals      by viewModel.dealsForList(listId).collectAsState(initial = emptyList())
    val totalPrice by viewModel.totalPriceForList(listId).collectAsState(initial = 0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shopping list") },
                actions = {
                    TextButton(onClick = onRecommend) { Text("Suggestions") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddProduct) {
                Icon(Icons.Default.Add, "Add product")
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {

            // ── Deal banners ──────────────────────────────────────────────
            if (deals.isNotEmpty()) {
                item {
                    Surface(
                        color    = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        shape    = MaterialTheme.shapes.medium,
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("💰 Price deals available!", style = MaterialTheme.typography.titleSmall)
                            deals.take(3).forEach { deal ->
                                Text("• ${deal.productName} at ${deal.storeName}: €${deal.dealPrice}",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // ── Items with swipe-to-delete ────────────────────────────────
            items(items, key = { it.id }) { item ->
                SwipeToDeleteItem(
                    item     = item,
                    onDelete = { viewModel.removeItem(item.id) },
                )
                HorizontalDivider()
            }

            // ── Total price footer ────────────────────────────────────────
            if (items.isNotEmpty()) {
                item {
                    ListItem(
                        headlineContent = {
                            Text(
                                "Total: €${"%.2f".format(totalPrice)}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteItem(item: ListItem, onDelete: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { it == SwipeToDismissBoxValue.EndToStart },
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
        }
    }

    SwipeToDismissBox(
        state            = dismissState,
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart)
                    MaterialTheme.colorScheme.errorContainer
                else
                    Color.Transparent,
                label = "swipe_bg",
            )
            Box(
                Modifier.fillMaxSize().background(color).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
        enableDismissFromStartToEnd = false,
    ) {
        ListItem(
            headlineContent   = { Text(item.product.name) },
            supportingContent = { Text("${item.product.storeName} · €${"%.2f".format(item.product.price)} · qty ${item.qtyOrdered}") },
            trailingContent   = { Text(item.product.quantity) },
        )
    }
}
