package com.bitecoach.app.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.PriceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateListState(
    val isLoading: Boolean   = false,
    val error: String?       = null,
    val createdListId: Long? = null,
)

@HiltViewModel
class GroceryViewModel @Inject constructor(
    private val groceryRepository: GroceryRepository,
    private val priceRepository: PriceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val userId get() = authRepository.currentUserId() ?: ""

    val lists: StateFlow<List<GroceryList>> =
        groceryRepository.getAllLists(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _createState = MutableStateFlow(CreateListState())
    val createState: StateFlow<CreateListState> = _createState.asStateFlow()

    fun createList(name: String) {
        viewModelScope.launch {
            _createState.update { it.copy(isLoading = true, error = null) }
            try {
                val id = groceryRepository.createList(
                    GroceryList(userId = userId, name = name.trim(), createdDate = System.currentTimeMillis())
                )
                _createState.update { it.copy(isLoading = false, createdListId = id) }
            } catch (e: Exception) {
                _createState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun itemsForList(listId: Long): Flow<List<ListItem>> =
        groceryRepository.getItemsForList(listId)

    fun totalPriceForList(listId: Long): Flow<Double> =
        groceryRepository.observeListTotalPrice(listId)

    fun removeItem(itemId: Long) {
        viewModelScope.launch {
            runCatching { groceryRepository.removeItemFromList(itemId) }
        }
    }

    fun deleteList(listId: Long) {
        viewModelScope.launch {
            runCatching { groceryRepository.deleteList(listId) }
        }
    }

    fun dealsForList(listId: Long): Flow<List<PriceDeal>> =
        groceryRepository.getItemsForList(listId)
            .flatMapLatest { items ->
                val names = items.map { it.product.name }
                priceRepository.getDealsForUser(userId).map { deals ->
                    deals.filter { deal -> names.any { it.equals(deal.productName, ignoreCase = true) } }
                }
            }
}
