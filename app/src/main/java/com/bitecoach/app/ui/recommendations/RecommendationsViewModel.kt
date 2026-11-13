package com.bitecoach.app.ui.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.usecase.GenerateRecommendationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val generateRecommendationsUseCase: GenerateRecommendationsUseCase,
    private val groceryRepository: GroceryRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _recommendations = MutableStateFlow<List<Recommendation>>(emptyList())
    val recommendations: StateFlow<List<Recommendation>> = _recommendations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun load(listId: Long) {
        val userId = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val items = groceryRepository.getItemsForList(listId).first()
                val recs  = generateRecommendationsUseCase(userId, items)
                _recommendations.value = recs
            } catch (_: Exception) {
                // Surface errors gracefully in a production build
            } finally {
                _isLoading.value = false
            }
        }
    }
}
