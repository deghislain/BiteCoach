package com.bitecoach.app.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitecoach.core.common.InputSanitizer
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.ChatRepository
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
    val isLoadingHistory: Boolean   = true,
    val error: String?              = null,
)

/**
 * ViewModel for the NutritionCoach chat screen.
 *
 * Memory design:
 *  - On init, the full conversation history is loaded from Room and displayed
 *    in the UI so the user sees their previous turns immediately.
 *  - Each [sendMessage] call passes the last [ChatRepository.CONTEXT_WINDOW]
 *    turns to Groq (handled inside [AskNutritionCoachUseCase]), then persists
 *    both the user turn and the assistant reply to Room.
 *  - The UI observes the Room flow so the transcript stays in sync with
 *    what was actually stored.
 */
@HiltViewModel
class NutritionCoachViewModel @Inject constructor(
    private val askNutritionCoachUseCase: AskNutritionCoachUseCase,
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NutritionCoachUiState())
    val uiState: StateFlow<NutritionCoachUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    // ── History loading ───────────────────────────────────────────────────────

    /**
     * Subscribes to the Room [ChatRepository.observeAll] Flow so that the UI
     * transcript is always in sync with the persisted history.
     * Runs for the lifetime of the ViewModel.
     */
    private fun loadHistory() {
        val userId = authRepository.currentUserId() ?: run {
            _uiState.update { it.copy(isLoadingHistory = false) }
            return
        }
        viewModelScope.launch {
            chatRepository.observeAll(userId).collect { dbMessages ->
                _uiState.update { state ->
                    state.copy(
                        messages = dbMessages.map { msg ->
                            ChatMessage(
                                role = if (msg.role == "user") ChatMessage.Role.USER
                                       else                   ChatMessage.Role.COACH,
                                text = msg.content,
                            )
                        },
                        isLoadingHistory = false,
                    )
                }
            }
        }
    }

    // ── Input & send ──────────────────────────────────────────────────────────

    fun onInputChange(text: String) =
        // Cap input length in the UI state so the text field never accumulates
        // more than MAX_COACH_MESSAGE_LENGTH characters. This protects the Groq
        // context window and prevents prompt injection via enormous inputs. (OWASP M4)
        _uiState.update { it.copy(inputText = text.take(InputSanitizer.MAX_COACH_MESSAGE_LENGTH), error = null) }

    fun sendMessage() {
        // Trim and strip HTML tags before sending to the LLM. The system prompt
        // already instructs the model to ignore injection attempts, but we
        // sanitize at the boundary too. (OWASP M4 — LLM prompt injection)
        val question = InputSanitizer.sanitize(
            _uiState.value.inputText,
            InputSanitizer.MAX_COACH_MESSAGE_LENGTH,
        )
        if (question.isBlank()) return

        val userId = authRepository.currentUserId() ?: run {
            _uiState.update { it.copy(error = "Not signed in.") }
            return
        }

        // Clear input and show thinking indicator immediately
        _uiState.update {
            it.copy(
                inputText  = "",
                isThinking = true,
                error      = null,
            )
        }

        // Note: we do NOT manually append the user bubble here — the Room flow
        // observer above will append it automatically once the use-case persists it.

        viewModelScope.launch {
            try {
                // AskNutritionCoachUseCase saves both turns to Room.
                // The observeAll flow collector above will update the UI.
                askNutritionCoachUseCase(userId = userId, question = question)
                _uiState.update { it.copy(isThinking = false) }
            } catch (e: Exception) {
                android.util.Log.e("NutritionCoach", "Groq call failed", e)
                val errorMessage = when {
                    e.message?.contains("401") == true ||
                    e.message?.contains("invalid_api_key") == true ->
                        "⚠️ Coach unavailable: API key not configured. Set GROQ_API_KEY in local.properties."
                    e.message?.contains("Unable to resolve host") == true ||
                    e.message?.contains("Failed to connect") == true ->
                        "⚠️ No internet connection. Please check your network and try again."
                    else ->
                        "⚠️ Could not reach the coach (${e.javaClass.simpleName}). Please try again."
                }
                // Error bubble is added manually since it was not persisted
                _uiState.update {
                    it.copy(
                        messages   = it.messages + ChatMessage(ChatMessage.Role.COACH, errorMessage),
                        isThinking = false,
                        error      = null,
                    )
                }
            }
        }
    }
}
