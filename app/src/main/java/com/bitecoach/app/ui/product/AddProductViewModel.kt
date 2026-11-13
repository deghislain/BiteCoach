package com.bitecoach.app.ui.product

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.data.ocr.NutritionLabelOcrProcessor
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class AddProductUiState(
    val name: String          = "",
    val description: String   = "",
    val price: String         = "",
    val storeName: String     = "",
    val quantity: String      = "",
    val photoUri: Uri?        = null,
    val nutritionFacts: NutritionFacts? = null,
    val isLoading: Boolean    = false,
    val error: String?        = null,
    val saved: Boolean        = false,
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

    fun onNameChange(v: String)        = _uiState.update { it.copy(name = v) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onPriceChange(v: String)       = _uiState.update { it.copy(price = v) }
    fun onStoreChange(v: String)       = _uiState.update { it.copy(storeName = v) }
    fun onQuantityChange(v: String)    = _uiState.update { it.copy(quantity = v) }

    /** Pre-fill form from an existing product and add it directly to the list. */
    fun selectProduct(product: Product, listId: Long) {
        viewModelScope.launch {
            val userId = authRepository.currentUserId() ?: return@launch
            groceryRepository.addItemToList(ListItem(listId = listId, product = product))
            _uiState.update { it.copy(saved = true) }
        }
    }

    /** Create a temp file URI for CameraX / TakePicture contract. */
    fun preparePhotoUri(context: Context): Uri {
        val file = File(context.cacheDir, "nutrition_label_${System.currentTimeMillis()}.jpg")
        val uri  = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        _uiState.update { it.copy(photoUri = uri) }
        return uri
    }

    /** Called after the camera returns success — run OCR on the captured image. */
    fun onPhotoTaken(context: Context) {
        val uri = _uiState.value.photoUri ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val facts = withContext(Dispatchers.IO) {
                runCatching { ocrProcessor.extractFromUri(uri, context) }.getOrNull()
            }
            _uiState.update { it.copy(isLoading = false, nutritionFacts = facts) }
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
            _uiState.update { it.copy(isLoading = true, error = null) }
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
                _uiState.update { it.copy(isLoading = false, saved = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}
