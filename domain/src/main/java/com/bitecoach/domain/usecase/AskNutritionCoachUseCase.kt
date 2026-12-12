package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.CoachMessage
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.ChatRepository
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
    private val chatRepository: ChatRepository,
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

        // Load sliding context window from persistent memory
        val history = chatRepository.getRecentForGroq(userId)

        // Call Groq with full history
        val reply = groqRepository.chatWithHistory(systemPrompt, history, userMessage)

        // Persist both turns so future calls have them in context
        chatRepository.save(CoachMessage(userId = userId, role = "user",      content = userMessage))
        chatRepository.save(CoachMessage(userId = userId, role = "assistant", content = reply))

        // Prune if the table is growing beyond the hard limit
        if (chatRepository.count(userId) > ChatRepository.HARD_LIMIT) {
            chatRepository.trimToHardLimit(userId)
        }

        return reply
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
            "The person you're talking to is ${user.age} years old, weighs ${user.weightKg} kg, " +
            "and their goal is to ${user.dietGoal.toReadable()}." +
            user.illnesses.takeIf { it.isNotEmpty() }
                ?.let { " They have the following health conditions: ${it.joinToString()}." }
                .orEmpty()
        } else {
            "You don't have a profile for this user, so give general healthy-eating advice."
        }

        return """
            You are BiteCoach, a friendly and knowledgeable nutrition coach inside a grocery app.
            Talk to the user like a real person — warm, clear, and conversational. No bullet lists,
            no numbered steps, no markdown symbols. Just plain sentences the way a friend who
            happens to be a nutritionist would speak.

            Keep your answers focused and to the point. If the user asks about a grocery list,
            walk through the highlights in a natural way — mention what stands out (good or bad),
            and finish with a simple overall take. Avoid clinical or robotic language.

            $profileSection
        """.trimIndent()
    }

    private fun DietGoal.toReadable(): String = when (this) {
        DietGoal.EAT_HEALTHIER -> "eat healthier"
        DietGoal.LOSE_WEIGHT   -> "lose weight"
        DietGoal.GAIN_WEIGHT   -> "gain weight"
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
