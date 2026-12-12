package com.bitecoach.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── Request ──────────────────────────────────────────────────────────────────

@Serializable
data class GroqChatRequest(
    val model: String = GroqDtos.MODEL,
    val messages: List<GroqMessage>,
    /** Caps randomness — 0 = deterministic, 1 = most creative. */
    val temperature: Double = 0.4,
    /** Maximum tokens in the LLM response.
     *  Raised to 1024 to accommodate reasoning models (e.g. openai/gpt-oss-120b)
     *  that consume part of the budget on internal scratchpad tokens. */
    @SerialName("max_tokens") val maxTokens: Int = 1024,
)

@Serializable
data class GroqMessage(
    /** "system", "user", or "assistant" */
    val role: String,
    val content: String,
)

// ── Response ─────────────────────────────────────────────────────────────────

@Serializable
data class GroqChatResponse(
    val id: String,
    val model: String,
    val choices: List<GroqChoice>,
    val usage: GroqUsage,
)

@Serializable
data class GroqChoice(
    val index: Int,
    val message: GroqMessage,
    /** "stop" | "length" | "tool_calls" | "content_filter" */
    @SerialName("finish_reason") val finishReason: String,
)

@Serializable
data class GroqUsage(
    @SerialName("prompt_tokens")     val promptTokens: Int,
    @SerialName("completion_tokens") val completionTokens: Int,
    @SerialName("total_tokens")      val totalTokens: Int,
)

// ── Constants ─────────────────────────────────────────────────────────────────

object GroqDtos {
    /**
     * Groq model identifier used by all agents in this application.
     *
     * NOTE: llama-3.3-70b-versatile requires a Groq developer-tier API key.
     * This key has access to openai/gpt-oss-120b which is the best available
     * model on this plan and is well-suited for nutrition coaching tasks.
     */
    const val MODEL = "openai/gpt-oss-120b"

    const val ROLE_SYSTEM    = "system"
    const val ROLE_USER      = "user"
    const val ROLE_ASSISTANT = "assistant"
}
