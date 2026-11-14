package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.model.RecommendationType
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.PriceRepository
import com.bitecoach.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Aggregates the last 90 days of shopping history and builds
 * diet + price recommendations for a newly created list.
 *
 * Diet recommendations are enriched by an LLM call to Groq
 * (`llama-3.3-70b-versatile`) which generates a personalised plain-text
 * summary on top of the rule-based signals already computed locally.
 */
class GenerateRecommendationsUseCase @Inject constructor(
    private val groceryRepository: GroceryRepository,
    private val priceRepository: PriceRepository,
    private val userRepository: UserRepository,
    private val groqRepository: GroqRepository,
) {
    suspend operator fun invoke(userId: String, newListItems: List<ListItem>): List<Recommendation> {
        val recommendations = mutableListOf<Recommendation>()

        val user = userRepository.getUser(userId).first() ?: return emptyList()
        val ninetyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)

        // ── Aggregate nutrition from last 90 days ─────────────────────────
        val recentLists = groceryRepository.getListsInRange(userId, ninetyDaysAgo).first()
        val allItems    = recentLists.flatMap { list ->
            groceryRepository.getItemsForList(list.id).first()
        }
        val totals      = allItems.aggregateNutrition()

        // ── Rule-based diet recommendations ──────────────────────────────
        val ruleBased = buildDietSuggestions(user.dietGoal, totals, allItems)
        recommendations += ruleBased

        // ── LLM-enriched diet summary (Groq agent) ────────────────────────
        recommendations += buildGroqDietSummary(
            goal     = user.dietGoal.name,
            illnesses = user.illnesses,
            totals   = totals,
            newItems = newListItems,
        )

        // ── Price recommendations ─────────────────────────────────────────
        val deals = priceRepository.getDealsForUser(userId).first()
        recommendations += buildPriceSuggestions(newListItems, deals)

        return recommendations
    }

    private fun buildDietSuggestions(
        goal: DietGoal,
        totals: NutritionFacts,
        items: List<ListItem>,
    ): List<Recommendation> {
        val suggestions = mutableListOf<Recommendation>()
        when (goal) {
            DietGoal.LOSE_WEIGHT -> {
                if (totals.calories > CALORIE_THRESHOLD_LOSE) {
                    val highCalItems = items
                        .filter { (it.product.nutritionFacts?.calories ?: 0.0) > 300 }
                        .map { it.product.name }
                        .distinct().take(3)
                    if (highCalItems.isNotEmpty()) {
                        suggestions += Recommendation(
                            type        = RecommendationType.DIET,
                            title       = "Reduce calorie intake",
                            body        = "Based on your goal to lose weight, consider reducing: ${highCalItems.joinToString()}. " +
                                          "These are high in calories relative to your 90-day average.",
                            productName = highCalItems.first(),
                        )
                    }
                }
                if (totals.sugarG > SUGAR_THRESHOLD_G) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "High sugar detected",
                        body  = "Your 90-day diet contained ${totals.sugarG.toInt()} g of sugar. " +
                                "Consider swapping sugary items for lower-sugar alternatives.",
                    )
                }
            }
            DietGoal.GAIN_WEIGHT -> {
                if (totals.proteinG < PROTEIN_THRESHOLD_G) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "Increase protein intake",
                        body  = "To support weight gain, aim for more protein-rich foods. " +
                                "Your 90-day average was ${totals.proteinG.toInt()} g/day.",
                    )
                }
            }
            DietGoal.EAT_HEALTHIER -> {
                if (totals.saturatedFatG > SAT_FAT_THRESHOLD_G) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "Reduce saturated fat",
                        body  = "Your 90-day diet was high in saturated fats (${totals.saturatedFatG.toInt()} g). " +
                                "Consider replacing with unsaturated fat sources.",
                    )
                }
            }
        }
        return suggestions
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
                nutrition totals and their new grocery list, write one short paragraph
                (max 80 words) of personalised dietary advice.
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

    private fun buildPriceSuggestions(
        newItems: List<ListItem>,
        deals: List<PriceDeal>,
    ): List<Recommendation> {
        return newItems.mapNotNull { item ->
            val matchingDeals = deals.filter {
                it.productName.equals(item.product.name, ignoreCase = true) &&
                it.dealPrice < item.product.price
            }
            val bestDeal = matchingDeals.minByOrNull { it.dealPrice } ?: return@mapNotNull null
            val saving   = item.product.price - bestDeal.dealPrice
            Recommendation(
                type        = RecommendationType.PRICE,
                title       = "Better price for ${item.product.name}",
                body        = "\"${bestDeal.storeName}\" currently offers ${item.product.name} for " +
                              "€${bestDeal.dealPrice} (you usually pay €${item.product.price}).",
                productName = item.product.name,
                storeName   = bestDeal.storeName,
                saving      = saving,
            )
        }
    }

    private fun List<ListItem>.aggregateNutrition(): NutritionFacts {
        var cal = 0.0; var fat = 0.0; var sat = 0.0
        var sugar = 0.0; var prot = 0.0; var carbs = 0.0
        forEach { item ->
            val n = item.product.nutritionFacts ?: return@forEach
            val factor = item.qtyOrdered.toDouble()
            cal   += n.calories    * factor
            fat   += n.fatG        * factor
            sat   += n.saturatedFatG * factor
            sugar += n.sugarG      * factor
            prot  += n.proteinG    * factor
            carbs += n.carbsG      * factor
        }
        return NutritionFacts(
            calories = cal, fatG = fat, saturatedFatG = sat,
            sugarG = sugar, proteinG = prot, carbsG = carbs,
        )
    }

    private companion object {
        const val CALORIE_THRESHOLD_LOSE = 180_000.0 // kcal over 90 days (~2000/day)
        const val SUGAR_THRESHOLD_G      = 8_100.0   // 90 g/day × 90 days
        const val PROTEIN_THRESHOLD_G    = 4_500.0   // 50 g/day × 90 days
        const val SAT_FAT_THRESHOLD_G    = 1_800.0   // 20 g/day × 90 days
    }
}
