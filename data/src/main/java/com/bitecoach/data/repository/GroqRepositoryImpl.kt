package com.bitecoach.data.repository

import com.bitecoach.data.network.GroqApiService
import com.bitecoach.data.network.dto.GroqChatRequest
import com.bitecoach.data.network.dto.GroqDtos
import com.bitecoach.data.network.dto.GroqMessage
import com.bitecoach.domain.repository.GroqRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sends prompts to the Groq API and returns the assistant's plain-text reply.
 *
 * Uses model [GroqDtos.MODEL] (`llama-3.3-70b-versatile`) for all requests.
 */
@Singleton
class GroqRepositoryImpl @Inject constructor(
    private val groqApiService: GroqApiService,
) : GroqRepository {

    override suspend fun chat(systemPrompt: String, userMessage: String): String {
        val request = GroqChatRequest(
            messages = listOf(
                GroqMessage(role = GroqDtos.ROLE_SYSTEM, content = systemPrompt),
                GroqMessage(role = GroqDtos.ROLE_USER,   content = userMessage),
            ),
        )
        val response = groqApiService.chatCompletion(request)
        return response.choices
            .firstOrNull()
            ?.message
            ?.content
            ?: error("Groq returned an empty choices list for model ${GroqDtos.MODEL}")
    }
}
