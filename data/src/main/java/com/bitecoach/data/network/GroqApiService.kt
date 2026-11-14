package com.bitecoach.data.network

import com.bitecoach.data.network.dto.GroqChatRequest
import com.bitecoach.data.network.dto.GroqChatResponse
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Retrofit service targeting the Groq OpenAI-compatible chat completion API.
 *
 * Base URL: https://api.groq.com/openai/v1/
 * Authentication: injected as `Authorization: Bearer <key>` by [GroqInterceptor].
 */
interface GroqApiService {

    /**
     * Submit a chat completion request to Groq.
     *
     * @param request  The chat request body (model, messages, temperature, max_tokens).
     * @return         The model's response including the generated message and token usage.
     */
    @POST("chat/completions")
    suspend fun chatCompletion(@Body request: GroqChatRequest): GroqChatResponse
}
