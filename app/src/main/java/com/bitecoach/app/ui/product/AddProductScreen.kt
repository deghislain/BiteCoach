package com.bitecoach.app.ui.product

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage

/**
 * Screen for adding a new product to a grocery list.
 *
 * Camera / permission flow:
 *  1. When the product name field loses focus (or the user moves on), a prompt
 *     dialog asks whether to scan the nutrition label.
 *  2. Tapping "Open camera" triggers [cameraPermissionLauncher] if permission
 *     is not yet granted, or launches the camera directly if it already is.
 *  3. After the camera returns, [AddProductViewModel.onPhotoTaken] runs ML Kit
 *     OCR + [NutritionParser] on a background thread and updates [OcrStatus].
 *  4. The parsed [NutritionFacts] is stored on the [Product] when saved.
 *
 * Permission rationale is shown in an [AlertDialog] *before* the system prompt
 * so the user understands *why* the camera is needed. After granting, the
 * camera is launched immediately so the user does not need to tap again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    listId: Long,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: AddProductViewModel = hiltViewModel(),
) {
    val uiState     by viewModel.uiState.collectAsState()
    val suggestions by viewModel.searchResults.collectAsState()
    val context     = LocalContext.current

    // Navigate away once the product has been saved
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onDone()
    }

    // ── Permission + camera + gallery launchers ────────────────────────────────

    // Camera: captures to a temp URI pre-allocated by preparePhotoUri()
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) viewModel.onPhotoTaken(context)
    }

    // Gallery: lets the user pick any image/* from the device photo library
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.onGalleryImagePicked(uri, context)
    }

    // Helper: allocate a URI and launch the camera – called once permission is confirmed
    fun launchCamera() {
        val uri = viewModel.preparePhotoUri(context)
        cameraLauncher.launch(uri)
    }

    // Step 1: request camera permission; if granted, launch the camera immediately
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        // Denied → viewModel keeps showCameraPrompt=false; the inline button in
        // NutritionLabelSection shows the permanent-denial nudge via its own state.
    }

    // Track whether the rationale dialog should be shown before the system prompt.
    // We show our own rationale first (Material3 styled), then launch the system request.
    var showPermissionRationale by remember { mutableStateOf(false) }

    // Shared entry-point for any "open camera" tap — checks permission state first
    fun onOpenCamera() {
        val permissionResult = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        )
        when {
            permissionResult == PackageManager.PERMISSION_GRANTED -> launchCamera()
            // Show our branded rationale before the system dialog
            else -> showPermissionRationale = true
        }
    }

    // ── Permission rationale dialog ────────────────────────────────────────────
    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            icon    = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
            title   = { Text("Camera permission needed") },
            text    = {
                Text(
                    "BiteCoach needs camera access to scan this product's nutrition " +
                    "label. The photo is processed entirely on-device — it is never " +
                    "uploaded to any server.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    showPermissionRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Text("Allow camera")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text("Not now")
                }
            },
        )
    }

    // ── Camera prompt dialog (triggered after product name is entered) ─────────
    if (uiState.showCameraPrompt) {
        AlertDialog(
            onDismissRequest = viewModel::dismissCameraPrompt,
            icon    = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
            title   = { Text("Scan nutrition label?") },
            text    = {
                Text(
                    "Take a photo of the product's nutrition facts label. " +
                    "BiteCoach will read the values automatically and use them " +
                    "to give you personalised dietary recommendations.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.dismissCameraPrompt()
                    onOpenCamera()
                }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Open camera")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCameraPrompt) {
                    Text("Skip for now")
                }
            },
        )
    }

    // ── Main scaffold ──────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Add product") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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

            // ── Product name — focus-loss triggers camera prompt ───────────────
            OutlinedTextField(
                value           = uiState.name,
                onValueChange   = viewModel::onNameChange,
                label           = { Text("Product name") },
                singleLine      = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { viewModel.onNameFocusLost() }),
                modifier        = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (!it.isFocused) viewModel.onNameFocusLost() },
            )

            // Autocomplete suggestion card
            if (suggestions.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEach { product ->
                        ListItem(
                            headlineContent   = { Text(product.name) },
                            supportingContent = { Text("${product.storeName} · €${product.price}") },
                            modifier          = Modifier.clickable {
                                viewModel.selectProduct(product, listId)
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }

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

            // ── Nutrition label section ────────────────────────────────────────
            NutritionLabelSection(
                uiState          = uiState,
                onTakePhoto      = ::onOpenCamera,
                onPickFromGallery = { galleryLauncher.launch("image/*") },
            )

            HorizontalDivider()

            Button(
                onClick  = { viewModel.addProduct(listId) },
                modifier = Modifier.fillMaxWidth(),
                enabled  = uiState.name.isNotBlank() &&
                           uiState.price.isNotBlank() &&
                           !uiState.isSaving &&
                           uiState.ocrStatus != OcrStatus.SCANNING,
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text("Add to list")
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

// ── Nutrition label section ────────────────────────────────────────────────────

@Composable
private fun NutritionLabelSection(
    uiState: AddProductUiState,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // Section header + status badge
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text     = "Nutrition facts label",
                style    = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            when (uiState.ocrStatus) {
                OcrStatus.SUCCESS -> Icon(
                    imageVector        = Icons.Default.CheckCircle,
                    contentDescription = "Nutrition data extracted",
                    tint               = MaterialTheme.colorScheme.primary,
                )
                OcrStatus.FAILED -> Icon(
                    imageVector        = Icons.Default.Warning,
                    contentDescription = "Could not read label",
                    tint               = MaterialTheme.colorScheme.error,
                )
                else -> Unit
            }
        }

        // Status-specific content
        when (uiState.ocrStatus) {
            OcrStatus.SCANNING -> {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text  = "Reading nutrition label…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OcrStatus.FAILED -> {
                Text(
                    text  = "Could not read the label automatically. " +
                            "You can still save the product — retake the photo or skip.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            OcrStatus.SUCCESS -> {
                uiState.photoUri?.let { uri ->
                    LabelPhoto(uri)
                }
                uiState.nutritionFacts?.let { n ->
                    NutritionFactsSummary(n)
                }
            }

            OcrStatus.IDLE -> {
                uiState.photoUri?.let { uri ->
                    LabelPhoto(uri)
                }
                if (uiState.photoUri == null) {
                    Text(
                        text  = "No photo taken yet. Scanning the nutrition label enables " +
                                "personalised dietary recommendations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Camera + gallery buttons side by side
        val buttonsEnabled = uiState.ocrStatus != OcrStatus.SCANNING
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick  = onTakePhoto,
                modifier = Modifier.weight(1f),
                enabled  = buttonsEnabled,
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (uiState.photoUri == null) "Camera" else "Retake")
            }
            OutlinedButton(
                onClick  = onPickFromGallery,
                modifier = Modifier.weight(1f),
                enabled  = buttonsEnabled,
            ) {
                Icon(Icons.Default.Photo, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Gallery")
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun LabelPhoto(uri: Uri) {
    AsyncImage(
        model              = uri,
        contentDescription = "Nutrition label photo",
        modifier           = Modifier
            .fillMaxWidth()
            .height(180.dp),
    )
}

@Composable
private fun NutritionFactsSummary(n: com.bitecoach.domain.model.NutritionFacts) {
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
                text  = "Extracted nutrition facts (per serving)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            NutritionRow("Energy",        "${n.calories.toInt()} kcal")
            NutritionRow("Fat",           "${n.fatG.toInt()} g")
            if (n.saturatedFatG > 0) NutritionRow("  of which saturates", "${n.saturatedFatG.toInt()} g")
            NutritionRow("Carbohydrates", "${n.carbsG.toInt()} g")
            if (n.sugarG > 0)         NutritionRow("  of which sugars",   "${n.sugarG.toInt()} g")
            NutritionRow("Protein",       "${n.proteinG.toInt()} g")
            if (n.fibreG > 0) NutritionRow("Fibre", "${n.fibreG.toInt()} g")
            if (n.saltG  > 0) NutritionRow("Salt",  "${n.saltG} g")
            if (n.servingSizeG != 100.0) NutritionRow("Serving size", "${n.servingSizeG.toInt()} g")
        }
    }
}

@Composable
private fun NutritionRow(label: String, value: String) {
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
