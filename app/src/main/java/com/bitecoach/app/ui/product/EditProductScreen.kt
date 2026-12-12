package com.bitecoach.app.ui.product

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage

/**
 * Edit-product screen.
 *
 * Pre-fills all fields from the existing product. The user can:
 *  - Edit name, description, price, store, quantity
 *  - View the existing nutrition facts
 *  - Retake / replace the nutrition label photo (camera or gallery)
 *  - Save changes (calls [ProductRepository.upsertProduct] via the ViewModel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProductScreen(
    productId: Long,
    listId: Long,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: EditProductViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Load once on first composition
    LaunchedEffect(productId) { viewModel.loadProduct(productId) }

    // Navigate back once save is confirmed
    LaunchedEffect(uiState.saved) { if (uiState.saved) onDone() }

    // ── Camera + gallery launchers ─────────────────────────────────────────────

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) viewModel.onPhotoTaken(context) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) viewModel.onGalleryImagePicked(uri, context) }

    fun launchCamera() {
        val uri = viewModel.preparePhotoUri(context)
        cameraLauncher.launch(uri)
    }

    var showPermissionRationale by remember { mutableStateOf(false) }

    fun onOpenCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) launchCamera() else showPermissionRationale = true
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) launchCamera() }

    // ── Permission rationale dialog ────────────────────────────────────────────
    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            icon    = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
            title   = { Text("Camera permission needed") },
            text    = { Text("BiteCoach needs camera access to scan this product's nutrition label.") },
            confirmButton = {
                Button(onClick = {
                    showPermissionRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) { Text("Allow camera") }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) { Text("Not now") }
            },
        )
    }

    // ── Loading state ──────────────────────────────────────────────────────────
    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // ── Main scaffold ──────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Edit product") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick  = viewModel::saveProduct,
                        enabled  = uiState.name.isNotBlank() &&
                                   uiState.price.isNotBlank() &&
                                   !uiState.isSaving &&
                                   uiState.ocrStatus != OcrStatus.SCANNING,
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                },
            )
        },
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

            OutlinedTextField(
                value           = uiState.name,
                onValueChange   = viewModel::onNameChange,
                label           = { Text("Product name") },
                singleLine      = true,
                modifier        = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value           = uiState.description,
                onValueChange   = viewModel::onDescriptionChange,
                label           = { Text("Short description") },
                modifier        = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value           = uiState.price,
                    onValueChange   = viewModel::onPriceChange,
                    label           = { Text("Price (€)") },
                    singleLine      = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier        = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value           = uiState.quantity,
                    onValueChange   = viewModel::onQuantityChange,
                    label           = { Text("Qty (e.g. 1 kg)") },
                    singleLine      = true,
                    modifier        = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value           = uiState.storeName,
                onValueChange   = viewModel::onStoreChange,
                label           = { Text("Store name") },
                singleLine      = true,
                modifier        = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            // ── Nutrition facts section ────────────────────────────────────────
            EditNutritionSection(
                uiState          = uiState,
                onTakePhoto      = ::onOpenCamera,
                onPickFromGallery = { galleryLauncher.launch("image/*") },
            )

            HorizontalDivider()

            // ── Save button ────────────────────────────────────────────────────
            Button(
                onClick  = viewModel::saveProduct,
                modifier = Modifier.fillMaxWidth(),
                enabled  = uiState.name.isNotBlank() &&
                           uiState.price.isNotBlank() &&
                           !uiState.isSaving &&
                           uiState.ocrStatus != OcrStatus.SCANNING,
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text("Save changes")
                }
            }

            uiState.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Nutrition section ─────────────────────────────────────────────────────────

@Composable
private fun EditNutritionSection(
    uiState: EditProductUiState,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // Header + status icon
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text     = "Nutrition facts label",
                style    = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            when (uiState.ocrStatus) {
                OcrStatus.SUCCESS -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Data extracted",
                    tint = MaterialTheme.colorScheme.primary,
                )
                OcrStatus.FAILED -> Icon(
                    Icons.Default.Warning,
                    contentDescription = "Could not read label",
                    tint = MaterialTheme.colorScheme.error,
                )
                else -> Unit
            }
        }

        when (uiState.ocrStatus) {
            OcrStatus.SCANNING -> Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Reading nutrition label…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OcrStatus.FAILED -> Text(
                "Could not read the label. You can retake the photo or skip.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )

            OcrStatus.SUCCESS -> {
                uiState.photoUri?.let { LabelThumbnail(it) }
                uiState.nutritionFacts?.let { EditNutritionSummary(it) }
            }

            OcrStatus.IDLE -> {
                uiState.photoUri?.let { LabelThumbnail(it) }
                if (uiState.photoUri == null && uiState.nutritionFacts == null) {
                    Text(
                        "No nutrition label scanned yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Show existing facts even without a photo (manual entry path)
                uiState.nutritionFacts?.let { EditNutritionSummary(it) }
            }
        }

        // Camera + gallery side by side
        val enabled = uiState.ocrStatus != OcrStatus.SCANNING
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick  = onTakePhoto,
                modifier = Modifier.weight(1f),
                enabled  = enabled,
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (uiState.photoUri == null) "Camera" else "Retake")
            }
            OutlinedButton(
                onClick  = onPickFromGallery,
                modifier = Modifier.weight(1f),
                enabled  = enabled,
            ) {
                Icon(Icons.Default.Photo, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Gallery")
            }
        }
    }
}

@Composable
private fun LabelThumbnail(uri: Uri) {
    AsyncImage(
        model              = uri,
        contentDescription = "Nutrition label photo",
        modifier           = Modifier
            .fillMaxWidth()
            .height(160.dp),
    )
}

@Composable
private fun EditNutritionSummary(n: com.bitecoach.domain.model.NutritionFacts) {
    Surface(
        color    = MaterialTheme.colorScheme.secondaryContainer,
        shape    = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier            = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                "Nutrition facts (per serving)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            EditNutritionRow("Energy",        "${n.calories.toInt()} kcal")
            EditNutritionRow("Fat",           "${n.fatG} g")
            if (n.saturatedFatG > 0) EditNutritionRow("  Saturated fat", "${n.saturatedFatG} g")
            EditNutritionRow("Carbohydrates", "${n.carbsG} g")
            if (n.sugarG > 0) EditNutritionRow("  Sugars",  "${n.sugarG} g")
            EditNutritionRow("Protein",       "${n.proteinG} g")
            if (n.fibreG > 0) EditNutritionRow("Fibre",  "${n.fibreG} g")
            if (n.saltG  > 0) EditNutritionRow("Salt",   "${n.saltG} g")
            if (n.servingSizeG != 100.0) EditNutritionRow("Serving size", "${n.servingSizeG.toInt()} g")
        }
    }
}

@Composable
private fun EditNutritionRow(label: String, value: String) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(value, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
