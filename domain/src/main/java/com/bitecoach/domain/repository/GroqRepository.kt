package com.bitecoach.domain.repository

import com.bitecoach.domain.model.CoachMessage

/**
 * Contract for all LLM agent calls that go through the Groq API.
 *
 * The interface lives in the domain layer so use-cases can depend on it
 * without importing any network/data details.
 */
interface GroqRepository {

    /**
     * Sends a single-turn chat completion (no history).
     * Used by [GenerateRecommendationsUseCase] and other non-conversational agents.
     */
    suspend fun chat(systemPrompt: String, userMessage: String): String

    /**
     * Sends a multi-turn chat completion with conversation history.
     *
     * @param systemPrompt  Instruction that shapes the model's persona/behaviour.
     * @param history       Prior turns as [CoachMessage] list (role + content),
     *                      chronological order, oldest first. Each message will be
     *                      mapped to its Groq role ("user" or "assistant").
     * @param userMessage   The new user message to append.
     * @return              The model's text reply, or throws on error.
     */
    suspend fun chatWithHistory(
        systemPrompt: String,
        history: List<CoachMessage>,
        userMessage: String,
    ): String
}
