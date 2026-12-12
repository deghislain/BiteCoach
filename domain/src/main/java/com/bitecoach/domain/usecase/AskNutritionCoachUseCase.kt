package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.GroceryRepository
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
 * If the user's question mentions a grocery list by name, the use-case
 * looks up that list in the database and appends each product's nutrition
 * facts to the user message so the model can reason over real data.
 */
class AskNutritionCoachUseCase @Inject constructor(
    private val groqRepository: GroqRepository,
    private val userRepository: UserRepository,
    private val groceryRepository: GroceryRepository,
) {
    /**
     * @param userId    Firebase UID of the current user.
     * @param question  Free-text question from the user or another agent.
     * @param context   Optional explicit nutrition facts (e.g. from a scanned label).
     * @return          The model's plain-text answer.
     */
    suspend operator fun invoke(
        userId: String,
        question: String,
        context: NutritionFacts? = null,
    ): String {
        val user         = userRepository.getUser(userId).first()
        val systemPrompt = buildSystemPrompt(user)
        val listContext  = resolveListContext(userId, question)
        val userMessage  = buildUserMessage(question, context, listContext)
        return groqRepository.chat(systemPrompt, userMessage)
    }

    // ── Grocery list resolution ───────────────────────────────────────────────

    /**
     * Scans [question] for grocery list name mentions, looks them up, and
     * returns a formatted nutrition summary of their products.
     * Returns null if no matching list is found or lists have no nutrition data.
     */
    private suspend fun resolveListContext(userId: String, question: String): String? {
        return try {
            val allLists = groceryRepository.getAllLists(userId).first()
            if (allLists.isEmpty()) return null

            // Find any list whose name appears (case-insensitive) in the question
            val mentionedList = allLists.firstOrNull { list ->
                question.contains(list.name, ignoreCase = true)
            } ?: return null

            val items = groceryRepository.getItemsForList(mentionedList.id).first()
            if (items.isEmpty()) return null

            val productsWithNutrition = items.mapNotNull { item ->
                val n = item.product.nutritionFacts ?: return@mapNotNull null
                buildProductNutritionLine(item.product.name, n)
            }

            if (productsWithNutrition.isEmpty()) return null

            buildString {
                appendLine("Grocery list \"${mentionedList.name}\" contains the following products with nutrition data:")
                productsWithNutrition.forEach { appendLine(it) }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildProductNutritionLine(name: String, n: NutritionFacts): String =
        "• $name: ${n.calories.toInt()} kcal | protein ${n.proteinG}g | " +
        "carbs ${n.carbsG}g (sugar ${n.sugarG}g) | fat ${n.fatG}g " +
        "(sat. ${n.saturatedFatG}g) | fibre ${n.fibreG}g | salt ${n.saltG}g " +
        "| serving ${n.servingSizeG}g"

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

    private fun buildUserMessage(
        question: String,
        facts: NutritionFacts?,
        listContext: String?,
    ): String {
        val parts = mutableListOf<String>()

        // Explicit nutrition label context (from camera scan)
        if (facts != null) {
            parts += """
                Nutrition facts for the product in question (per serving):
                - Calories: ${facts.calories} kcal
                - Protein: ${facts.proteinG} g
                - Carbohydrates: ${facts.carbsG} g  (of which sugar: ${facts.sugarG} g)
                - Fat: ${facts.fatG} g  (of which saturated: ${facts.saturatedFatG} g)
                - Fibre: ${facts.fibreG} g
                - Salt: ${facts.saltG} g
                - Serving size: ${facts.servingSizeG} g
            """.trimIndent()
        }

        // Grocery list nutrition context (looked up from DB)
        if (listContext != null) {
            parts += listContext.trim()
        }

        parts += question
        return parts.joinToString("\n\n")
    }
}
