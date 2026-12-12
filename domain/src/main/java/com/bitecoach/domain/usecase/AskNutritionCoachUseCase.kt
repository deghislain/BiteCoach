package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Agent use-case: asks the Groq `llama-3.3-70b-versatile` model a free-text
 * nutrition or diet question on behalf of the current user.
 *
 * The model is given a system prompt that describes its role as a personalised
 * nutrition coach and embeds the user's profile (goal, illnesses) so answers
 * are always contextualised.
 *
 * Usage from a ViewModel:
 * ```kotlin
 * val reply = askNutritionCoachUseCase(
 *     userId  = uid,
 *     question = "Is this product safe for a diabetic person?",
 * )
 * ```
 */
class AskNutritionCoachUseCase @Inject constructor(
    private val groqRepository: GroqRepository,
    private val userRepository: UserRepository,
) {
    /**
     * @param userId    Firebase UID of the current user.
     * @param question  Free-text question from the user or another agent.
     * @param context   Optional extra context (e.g. scanned nutrition facts) to append to
     *                  the user message so the model can reason over specific product data.
     * @return          The model's plain-text answer.
     */
    suspend operator fun invoke(
        userId: String,
        question: String,
        context: NutritionFacts? = null,
    ): String {
        val user = userRepository.getUser(userId).first()
        val systemPrompt = buildSystemPrompt(user)
        val userMessage  = buildUserMessage(question, context)
        return groqRepository.chat(systemPrompt, userMessage)
    }

    // ── Prompt builders ───────────────────────────────────────────────────────

    private fun buildSystemPrompt(user: User?): String {
        val profileSection = if (user != null) {
            """
            User profile:
            - Diet goal: ${user.dietGoal}
            - Known illnesses / dietary restrictions: ${user.illnesses.joinToString().ifEmpty { "none" }}
            - Age: ${user.age}  |  Weight: ${user.weightKg} kg
            """.trimIndent()
        } else {
            "No user profile is available; provide general nutrition advice."
        }

        return """
            You are BiteCoach, a personalised AI nutrition coach embedded in a
            grocery-shopping Android app. Your job is to give concise, evidence-based
            dietary advice that is safe and appropriate for the user described below.

            When evaluating a product or question:
            1. Consider whether the nutritional values are suitable for the user's
               specific diet goal and health conditions.
            2. Identify any single nutrient that is notably high or low relative to
               standard daily reference values (e.g. >30% DRV = "high").
            3. Give one clear, actionable recommendation (buy it, avoid it, or limit it).

            Always be encouraging, never alarmist, and keep answers under 150 words
            unless the user explicitly asks for more detail.

            $profileSection
        """.trimIndent()
    }

    private fun buildUserMessage(question: String, facts: NutritionFacts?): String {
        if (facts == null) return question
        val nutritionBlock = """
            Nutrition facts for the product in question (per serving):
            - Calories: ${facts.calories} kcal
            - Protein: ${facts.proteinG} g
            - Carbohydrates: ${facts.carbsG} g  (of which sugar: ${facts.sugarG} g)
            - Fat: ${facts.fatG} g  (of which saturated: ${facts.saturatedFatG} g)
            - Fibre: ${facts.fibreG} g
            - Salt: ${facts.saltG} g
            - Serving size: ${facts.servingSizeG} g

        """.trimIndent()
        return "$nutritionBlock\n$question"
    }
}
