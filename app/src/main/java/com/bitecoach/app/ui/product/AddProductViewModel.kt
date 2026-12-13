package com.bitecoach.app.ui.product

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.core.common.InputSanitizer
import com.bitecoach.data.ocr.NutritionLabelOcrProcessor
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/** Tracks the state of the OCR scan independently from the save operation. */
enum class OcrStatus { IDLE, SCANNING, SUCCESS, FAILED }

data class AddProductUiState(
    val name: String                    = "",
    val description: String             = "",
    val price: String                   = "",
    val storeName: String               = "",
    val quantity: String                = "",
    val photoUri: Uri?                  = null,
    val nutritionFacts: NutritionFacts? = null,
    val ocrStatus: OcrStatus            = OcrStatus.IDLE,
    /** True while the product is being saved — disables the "Add to list" button. */
    val isSaving: Boolean               = false,
    val error: String?                  = null,
    val saved: Boolean                  = false,
    /**
     * Set to true once the product name field loses focus or the user moves to the
     * next field, so the UI can prompt them to scan a nutrition label.
     */
    val showCameraPrompt: Boolean       = false,
)

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val groceryRepository: GroceryRepository,
    private val authRepository: AuthRepository,
    private val ocrProcessor: NutritionLabelOcrProcessor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProductUiState())
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    // Debounced autocomplete search
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Product>> =
        _uiState
            .map { it.name }
            .distinctUntilChanged()
            .debounce(300)
            .flatMapLatest { query ->
                val uid = authRepository.currentUserId() ?: return@flatMapLatest flowOf(emptyList())
                if (query.length < 2) flowOf(emptyList())
                else productRepository.searchProducts(uid, query)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onNameChange(v: String) = _uiState.update {
        // Sanitize and cap length on every keystroke — prevents stored XSS /
        // SQL metacharacter injection if the product name is later embedded in
        // a Groq prompt or displayed as markup. (OWASP M4)
        it.copy(name = InputSanitizer.sanitize(v, InputSanitizer.MAX_NAME_LENGTH), showCameraPrompt = false)
    }
    fun onDescriptionChange(v: String) = _uiState.update {
        it.copy(description = InputSanitizer.sanitize(v, InputSanitizer.MAX_DESCRIPTION_LENGTH))
    }
    fun onPriceChange(v: String)    = _uiState.update { it.copy(price = v.take(20)) }
    fun onStoreChange(v: String)    = _uiState.update {
        it.copy(storeName = InputSanitizer.sanitize(v, InputSanitizer.MAX_STORE_NAME_LENGTH))
    }
    fun onQuantityChange(v: String) = _uiState.update { it.copy(quantity = v.take(50)) }

    /**
     * Called when the product name field loses focus (or the user taps away).
     * If a name is entered and no photo has been taken yet, trigger the camera prompt.
     */
    fun onNameFocusLost() {
        val state = _uiState.value
        if (state.name.isNotBlank() && state.photoUri == null) {
            _uiState.update { it.copy(showCameraPrompt = true) }
        }
    }

    /** Dismiss the camera prompt without taking a photo. */
    fun dismissCameraPrompt() = _uiState.update { it.copy(showCameraPrompt = false) }

    /** Pre-fill form from an existing product and add it directly to the list. */
    fun selectProduct(product: Product, listId: Long) {
        viewModelScope.launch {
            groceryRepository.addItemToList(ListItem(listId = listId, product = product))
            _uiState.update { it.copy(saved = true) }
        }
    }

    /** Create a temp file URI for the TakePicture contract. */
    fun preparePhotoUri(context: Context): Uri {
        val file = File(context.cacheDir, "nutrition_label_${System.currentTimeMillis()}.jpg")
        val uri  = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        _uiState.update { it.copy(photoUri = uri, showCameraPrompt = false) }
        return uri
    }

    /** Called after the camera returns success — run OCR on the captured image. */
    fun onPhotoTaken(context: Context) {
        val uri = _uiState.value.photoUri ?: return
        runOcr(uri, context)
    }

    /**
     * Called when the user picks an image from the gallery.
     * Unlike [onPhotoTaken], the URI comes directly from the picker so we
     * update [photoUri] here before running OCR.
     */
    fun onGalleryImagePicked(uri: Uri, context: Context) {
        _uiState.update { it.copy(photoUri = uri, showCameraPrompt = false) }
        runOcr(uri, context)
    }

    private fun runOcr(uri: Uri, context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(ocrStatus = OcrStatus.SCANNING) }
            val facts = withContext(Dispatchers.IO) {
                runCatching { ocrProcessor.extractFromUri(uri, context) }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    ocrStatus      = if (facts != null) OcrStatus.SUCCESS else OcrStatus.FAILED,
                    nutritionFacts = facts,
                )
            }
        }
    }

    fun addProduct(listId: Long) {
        val state  = _uiState.value
        val userId = authRepository.currentUserId() ?: return
        val price  = state.price.toDoubleOrNull()
        if (state.name.isBlank() || price == null) {
            _uiState.update { it.copy(error = "Name and a valid price are required") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val product = Product(
                    userId         = userId,
                    name           = state.name.trim(),
                    description    = state.description.trim(),
                    price          = price,
                    storeName      = state.storeName.trim(),
                    quantity       = state.quantity.trim(),
                    nutritionFacts = state.nutritionFacts,
                    labelImagePath = state.photoUri?.path,
                )
                productRepository.upsertProduct(product)
                // Re-query to get the auto-generated id
                val saved = productRepository.searchProducts(userId, state.name.trim()).first()
                    .firstOrNull { it.name == state.name.trim() }
                    ?: product
                groceryRepository.addItemToList(ListItem(listId = listId, product = saved))
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message) }
            }
        }
    }
}
