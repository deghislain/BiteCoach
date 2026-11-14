package com.bitecoach.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.usecase.LoadProfileUseCase
import com.bitecoach.domain.usecase.SaveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val name: String                      = "",
    val age: String                       = "",
    val weight: String                    = "",
    val illnesses: String                 = "",
    val dietGoal: DietGoal                = DietGoal.EAT_HEALTHIER,
    val familyMembers: List<FamilyMember> = emptyList(),
    val isLoading: Boolean                = false,
    val error: String?                    = null,
    val saved: Boolean                    = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val loadProfileUseCase: LoadProfileUseCase,
    private val saveProfileUseCase: SaveProfileUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            loadProfileUseCase().collect { user ->
                user ?: return@collect
                _uiState.update {
                    it.copy(
                        name          = user.name,
                        age           = user.age.toString(),
                        weight        = user.weightKg.toString(),
                        illnesses     = user.illnesses.joinToString(", "),
                        dietGoal      = user.dietGoal,
                        familyMembers = user.familyMembers,
                    )
                }
            }
        }
    }

    fun onNameChange(v: String)       = _uiState.update { it.copy(name = v, error = null) }
    fun onAgeChange(v: String)        = _uiState.update { it.copy(age = v, error = null) }
    fun onWeightChange(v: String)     = _uiState.update { it.copy(weight = v, error = null) }
    fun onIllnessesChange(v: String)  = _uiState.update { it.copy(illnesses = v) }
    fun onDietGoalChange(g: DietGoal) = _uiState.update { it.copy(dietGoal = g) }

    fun addFamilyMember() {
        // userId is not known at ViewModel level — use empty string; repo fills it on save
        _uiState.update {
            it.copy(
                familyMembers = it.familyMembers + FamilyMember(
                    userId = "", name = "", age = 0, weightKg = 0.0,
                )
            )
        }
    }

    fun removeFamilyMember(index: Int) =
        _uiState.update {
            it.copy(familyMembers = it.familyMembers.toMutableList().also { l -> l.removeAt(index) })
        }

    fun updateFamilyMember(index: Int, member: FamilyMember) =
        _uiState.update {
            it.copy(familyMembers = it.familyMembers.toMutableList().also { l -> l[index] = member })
        }

    fun save() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                saveProfileUseCase(
                    name          = state.name,
                    ageText       = state.age,
                    weightText    = state.weight,
                    illnessesText = state.illnesses,
                    dietGoal      = state.dietGoal,
                    familyMembers = state.familyMembers,
                )
                _uiState.update { it.copy(isLoading = false, saved = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}
