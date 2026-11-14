package com.bitecoach.app.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.usecase.AskNutritionCoachUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A single message bubble in the chat transcript. */
data class ChatMessage(
    val role: Role,
    val text: String,
) {
    enum class Role { USER, COACH }
}

data class NutritionCoachUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String           = "",
    val isThinking: Boolean         = false,
    val error: String?              = null,
)

/**
 * ViewModel for the NutritionCoach chat screen.
 *
 * Each user message is forwarded to [AskNutritionCoachUseCase] which calls
 * the Groq `llama-3.3-70b-versatile` model and returns a plain-text reply.
 * The conversation history is kept as a [List<ChatMessage>] in [uiState].
 */
@HiltViewModel
class NutritionCoachViewModel @Inject constructor(
    private val askNutritionCoachUseCase: AskNutritionCoachUseCase,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NutritionCoachUiState())
    val uiState: StateFlow<NutritionCoachUiState> = _uiState.asStateFlow()

    fun onInputChange(text: String) =
        _uiState.update { it.copy(inputText = text, error = null) }

    fun sendMessage() {
        val question = _uiState.value.inputText.trim()
        if (question.isBlank()) return

        val userId = authRepository.currentUserId() ?: run {
            _uiState.update { it.copy(error = "Not signed in.") }
            return
        }

        // Append user bubble and clear input immediately
        _uiState.update {
            it.copy(
                messages    = it.messages + ChatMessage(ChatMessage.Role.USER, question),
                inputText   = "",
                isThinking  = true,
                error       = null,
            )
        }

        viewModelScope.launch {
            try {
                val reply = askNutritionCoachUseCase(userId = userId, question = question)
                _uiState.update {
                    it.copy(
                        messages   = it.messages + ChatMessage(ChatMessage.Role.COACH, reply),
                        isThinking = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        error      = "Could not reach the coach. Try again.",
                    )
                }
            }
        }
    }
}
