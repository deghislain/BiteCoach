package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.model.RecommendationType
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Orchestrator for Phase 4 recommendations.
 *
 * Delegates to the three standalone components introduced in Phase 4:
 *  - [ShoppingHistoryUseCase]  (task 4.1) — 90-day history aggregation
 *  - [DietAnalyzer]            (task 4.2) — threshold comparison
 *  - [DietSuggestionGenerator] (task 4.3) — rule-based card text
 *  - [PriceSuggestionUseCase]  (task 4.4) — cheapest-store cards
 *
 * Diet cards are additionally enriched by an LLM call to Groq
 * (`llama-3.3-70b-versatile`) which appends a personalised natural-language
 * tip on top of the rule-based signals. The Groq call is fire-and-forget
 * safe — any network failure silently returns an empty list so the rest of
 * the recommendations are still delivered.
 */
class GenerateRecommendationsUseCase @Inject constructor(
    private val shoppingHistoryUseCase: ShoppingHistoryUseCase,
    private val dietAnalyzer: DietAnalyzer,
    private val dietSuggestionGenerator: DietSuggestionGenerator,
    private val priceSuggestionUseCase: PriceSuggestionUseCase,
    private val userRepository: UserRepository,
    private val groqRepository: GroqRepository,
) {
    suspend operator fun invoke(userId: String, newListItems: List<ListItem>): List<Recommendation> {
        val user = userRepository.getUser(userId).first() ?: return emptyList()

        // 4.1 — aggregate last 90 days
        val history = shoppingHistoryUseCase(userId)

        // 4.2 — compare against thresholds
        val analysis = dietAnalyzer.analyze(user.dietGoal, history.items)

        // 4.3 — rule-based cards
        val recommendations = mutableListOf<Recommendation>()
        recommendations += dietSuggestionGenerator.generate(analysis)

        // LLM-enriched personalised tip (Groq agent)
        recommendations += buildGroqDietSummary(
            goal      = user.dietGoal.name,
            illnesses = user.illnesses,
            totals    = analysis.totals,
            newItems  = newListItems,
        )

        // 4.4 — price cards
        recommendations += priceSuggestionUseCase(userId, newListItems)

        return recommendations
    }

    /**
     * Calls the Groq `llama-3.3-70b-versatile` model to generate a
     * personalised, natural-language diet-analysis card for the new list.
     * Returns an empty list (silently) if the network call fails so the rest
     * of the recommendations are still delivered.
     */
    private suspend fun buildGroqDietSummary(
        goal: String,
        illnesses: List<String>,
        totals: NutritionFacts,
        newItems: List<ListItem>,
    ): List<Recommendation> {
        return try {
            val productNames = newItems.map { it.product.name }.distinct().take(10).joinToString()
            val systemPrompt = """
                You are a concise nutrition coach. Given a user's 90-day aggregated
                nutrition totals and their new grocery list, analyse the data and write
                one short paragraph (max 90 words) of personalised dietary advice.

                Analysis steps (do not output these, only output the final advice):
                1. Divide 90-day totals by 90 to get daily averages.
                2. Compare each average against standard daily reference values:
                   calories 2000 kcal, fat 70 g, saturated fat 20 g, sugar 50 g,
                   protein 50 g, carbs 260 g.
                3. Flag the top 1-2 nutrients that deviate most from the reference.
                4. Check whether the new grocery items will improve or worsen those
                   nutrients given the user's goal and health conditions.
                5. Write a single encouraging, actionable paragraph addressing the findings.

                User diet goal: $goal.
                Known health conditions: ${illnesses.joinToString().ifEmpty { "none" }}.
                Respond only with the advice text — no headers, no bullet points.
            """.trimIndent()
            val userMessage = """
                90-day nutrition totals:
                  Calories ${totals.calories.toInt()} kcal, Fat ${totals.fatG.toInt()} g,
                  Saturated fat ${totals.saturatedFatG.toInt()} g, Sugar ${totals.sugarG.toInt()} g,
                  Protein ${totals.proteinG.toInt()} g, Carbs ${totals.carbsG.toInt()} g.
                New grocery list items: $productNames.
                Provide a brief personalised diet tip based on the above.
            """.trimIndent()
            val body = groqRepository.chat(systemPrompt, userMessage)
            listOf(
                Recommendation(
                    type  = RecommendationType.DIET,
                    title = "Your personalised nutrition tip",
                    body  = body,
                )
            )
        } catch (_: Exception) {
            emptyList()
        }
    }
}
