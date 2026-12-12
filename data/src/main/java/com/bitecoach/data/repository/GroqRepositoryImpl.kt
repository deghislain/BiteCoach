package com.bitecoach.data.repository

import com.bitecoach.data.network.GroqApiService
import com.bitecoach.data.network.dto.GroqChatRequest
import com.bitecoach.data.network.dto.GroqDtos
import com.bitecoach.data.network.dto.GroqMessage
import com.bitecoach.domain.model.CoachMessage
import com.bitecoach.domain.repository.GroqRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroqRepositoryImpl @Inject constructor(
    private val groqApiService: GroqApiService,
) : GroqRepository {

    /** Single-turn call — no conversation history. */
    override suspend fun chat(systemPrompt: String, userMessage: String): String =
        complete(
            listOf(
                GroqMessage(role = GroqDtos.ROLE_SYSTEM, content = systemPrompt),
                GroqMessage(role = GroqDtos.ROLE_USER,   content = userMessage),
            )
        )

    /**
     * Multi-turn call with full conversation history.
     *
     * Builds the messages array as:
     *   [system] + [history turns in chronological order] + [new user message]
     *
     * [CoachMessage.role] is already "user" / "assistant" matching Groq's
     * expected values, so it is forwarded verbatim.
     */
    override suspend fun chatWithHistory(
        systemPrompt: String,
        history: List<CoachMessage>,
        userMessage: String,
    ): String = complete(
        buildList {
            add(GroqMessage(role = GroqDtos.ROLE_SYSTEM, content = systemPrompt))
            history.forEach { msg ->
                add(GroqMessage(role = msg.role, content = msg.content))
            }
            add(GroqMessage(role = GroqDtos.ROLE_USER, content = userMessage))
        }
    )

    private suspend fun complete(messages: List<GroqMessage>): String {
        val request  = GroqChatRequest(messages = messages)
        val response = groqApiService.chatCompletion(request)
        return response.choices
            .firstOrNull()
            ?.message
            ?.content
            ?: error("Groq returned an empty choices list for model ${GroqDtos.MODEL}")
    }
}
