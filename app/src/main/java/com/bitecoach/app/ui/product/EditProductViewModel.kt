package com.bitecoach.app.ui.product

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.data.ocr.NutritionLabelOcrProcessor
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class EditProductUiState(
    val name: String                    = "",
    val description: String             = "",
    val price: String                   = "",
    val storeName: String               = "",
    val quantity: String                = "",
    val photoUri: Uri?                  = null,
    val nutritionFacts: NutritionFacts? = null,
    val ocrStatus: OcrStatus            = OcrStatus.IDLE,
    val isSaving: Boolean               = false,
    val error: String?                  = null,
    val saved: Boolean                  = false,
    /** True while the product is being loaded from the DB. */
    val isLoading: Boolean              = true,
)

@HiltViewModel
class EditProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val ocrProcessor: NutritionLabelOcrProcessor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProductUiState())
    val uiState: StateFlow<EditProductUiState> = _uiState.asStateFlow()

    /** The original product loaded from the DB — kept to preserve fields we don't edit. */
    private var originalProduct: Product? = null

    /** Load the product and pre-fill all form fields. */
    fun loadProduct(productId: Long) {
        if (originalProduct != null) return   // already loaded
        viewModelScope.launch {
            val product = productRepository.getProductById(productId)
            if (product == null) {
                _uiState.update { it.copy(isLoading = false, error = "Product not found.") }
                return@launch
            }
            originalProduct = product
            _uiState.update {
                it.copy(
                    name           = product.name,
                    description    = product.description,
                    price          = product.price.toString(),
                    storeName      = product.storeName,
                    quantity       = product.quantity,
                    photoUri       = product.labelImagePath?.let { p -> Uri.parse(p) },
                    nutritionFacts = product.nutritionFacts,
                    ocrStatus      = if (product.nutritionFacts != null) OcrStatus.SUCCESS else OcrStatus.IDLE,
                    isLoading      = false,
                )
            }
        }
    }

    fun onNameChange(v: String)        = _uiState.update { it.copy(name = v) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onPriceChange(v: String)       = _uiState.update { it.copy(price = v) }
    fun onStoreChange(v: String)       = _uiState.update { it.copy(storeName = v) }
    fun onQuantityChange(v: String)    = _uiState.update { it.copy(quantity = v) }

    /** Create a temp URI for the camera TakePicture contract. */
    fun preparePhotoUri(context: Context): Uri {
        val file = File(context.cacheDir, "nutrition_label_${System.currentTimeMillis()}.jpg")
        val uri  = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        _uiState.update { it.copy(photoUri = uri) }
        return uri
    }

    /** Camera path: photo already written to [photoUri]. */
    fun onPhotoTaken(context: Context) {
        val uri = _uiState.value.photoUri ?: return
        runOcr(uri, context)
    }

    /** Gallery path: URI provided directly by the picker. */
    fun onGalleryImagePicked(uri: Uri, context: Context) {
        _uiState.update { it.copy(photoUri = uri) }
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

    /** Persist changes to the product. */
    fun saveProduct() {
        val base  = originalProduct ?: return
        val state = _uiState.value
        val price = state.price.toDoubleOrNull()
        if (state.name.isBlank() || price == null) {
            _uiState.update { it.copy(error = "Name and a valid price are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val updated = base.copy(
                    name           = state.name.trim(),
                    description    = state.description.trim(),
                    price          = price,
                    storeName      = state.storeName.trim(),
                    quantity       = state.quantity.trim(),
                    nutritionFacts = state.nutritionFacts,
                    labelImagePath = state.photoUri?.toString() ?: base.labelImagePath,
                )
                productRepository.upsertProduct(updated)
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message) }
            }
        }
    }
}
