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
    onEditProduct: (productId: Long) -> Unit,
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
                    onEdit   = { onEditProduct(item.product.id) },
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
private fun SwipeToDeleteItem(
    item: ListItem,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    // confirmValueChange is the correct place to trigger deletion: it fires
    // after the dismiss animation completes, so the item leaves the screen
    // cleanly before the ViewModel removes it from the list.
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
    )

    SwipeToDismissBox(
        state             = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val triggered = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val color by animateColorAsState(
                targetValue = if (triggered) MaterialTheme.colorScheme.errorContainer
                              else           Color.Transparent,
                label = "swipe_bg",
            )
            val scale by animateFloatAsState(
                targetValue = if (triggered) 1f else 0.75f,
                label = "swipe_icon_scale",
            )
            Box(
                Modifier.fillMaxSize().background(color).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector        = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint               = MaterialTheme.colorScheme.onErrorContainer,
                    modifier           = Modifier.scale(scale),
                )
            }
        },
    ) {
        // Surface gives the foreground content a solid background so the red
        // delete background is only revealed when swiping — not always visible.
        Surface(color = MaterialTheme.colorScheme.surface) {
            ListItem(
                headlineContent   = {
                    Text(
                        text     = item.product.name,
                        style    = MaterialTheme.typography.bodyLarge,
                        color    = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onEdit),
                    )
                },
                supportingContent = {
                    Text("${item.product.storeName} · €${"%.2f".format(item.product.price)} · qty ${item.qtyOrdered}")
                },
                // Trailing: package quantity label + explicit delete icon button
                trailingContent = {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (item.product.quantity.isNotBlank()) {
                            Text(
                                text  = item.product.quantity,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector        = Icons.Default.Delete,
                                contentDescription = "Remove from list",
                                tint               = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        }
    }
}
