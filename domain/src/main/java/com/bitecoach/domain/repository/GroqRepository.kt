package com.bitecoach.domain.repository

/**
 * Contract for all LLM agent calls that go through the Groq API.
 *
 * The interface lives in the domain layer so use-cases can depend on it
 * without importing any network/data details.
 */
interface GroqRepository {

    /**
     * Sends a single chat completion request to the Groq
     * `llama-3.3-70b-versatile` model and returns the assistant's reply.
     *
     * @param systemPrompt  Instruction that shapes the model's persona/behaviour.
     * @param userMessage   The actual user (or agent-constructed) message.
     * @return              The model's text reply, or throws on network/API error.
     */
    suspend fun chat(systemPrompt: String, userMessage: String): String
}
