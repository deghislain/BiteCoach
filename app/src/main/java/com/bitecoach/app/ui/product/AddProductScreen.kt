package com.bitecoach.app.ui.product

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.bitecoach.core.ui.permission.WithCameraPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    listId: Long,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: AddProductViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onDone()
    }

    // Autocomplete suggestions
    val suggestions by viewModel.searchResults.collectAsState()

    // Camera launcher (takes a photo to a temp file URI)
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) viewModel.onPhotoTaken(context)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Add product") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // ── Autocomplete product name ─────────────────────────────────
            OutlinedTextField(
                value         = uiState.name,
                onValueChange = viewModel::onNameChange,
                label         = { Text("Product name") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
            )
            if (suggestions.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEach { product ->
                        ListItem(
                            headlineContent = { Text(product.name) },
                            supportingContent = { Text("${product.storeName} · €${product.price}") },
                            modifier = Modifier.clickableProduct { viewModel.selectProduct(product, listId) },
                        )
                        HorizontalDivider()
                    }
                }
            }

            OutlinedTextField(
                value         = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label         = { Text("Short description") },
                modifier      = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value         = uiState.price,
                    onValueChange = viewModel::onPriceChange,
                    label         = { Text("Price (€)") },
                    singleLine    = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier      = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value         = uiState.quantity,
                    onValueChange = viewModel::onQuantityChange,
                    label         = { Text("Qty (e.g. 1 kg)") },
                    singleLine    = true,
                    modifier      = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value         = uiState.storeName,
                onValueChange = viewModel::onStoreChange,
                label         = { Text("Store name") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
            )

            // ── Nutrition label photo ─────────────────────────────────────
            Text("Nutrition facts label", style = MaterialTheme.typography.titleSmall)
            uiState.photoUri?.let { uri ->
                AsyncImage(
                    model    = uri,
                    contentDescription = "Nutrition label",
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                )
                uiState.nutritionFacts?.let { n ->
                    Text(
                        "Parsed: ${n.calories.toInt()} kcal · " +
                        "Fat ${n.fatG.toInt()} g · Protein ${n.proteinG.toInt()} g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            WithCameraPermission {
                OutlinedButton(
                    onClick  = {
                        val uri = viewModel.preparePhotoUri(context)
                        cameraLauncher.launch(uri)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (uiState.photoUri == null) "Take photo of label" else "Retake photo")
                }
            }

            Button(
                onClick  = { viewModel.addProduct(listId) },
                modifier = Modifier.fillMaxWidth(),
                enabled  = uiState.name.isNotBlank() && uiState.price.isNotBlank() && !uiState.isLoading,
            ) {
                if (uiState.isLoading) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Add to list")
            }

            uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// Helper extension to avoid repeating Modifier.clickable import
private fun Modifier.clickableProduct(onClick: () -> Unit) =
    this.clickable(onClick = onClick)
