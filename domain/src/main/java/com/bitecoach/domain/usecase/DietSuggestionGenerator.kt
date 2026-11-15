package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.model.RecommendationType
import javax.inject.Inject

/**
 * Task 4.3 — Pure rule-based text generation.
 *
 * Converts a [DietAnalyzer.DietAnalysis] into a list of human-readable
 * [Recommendation] cards. No network calls — deterministic and testable in
 * isolation. The LLM-enriched personalised tip is added separately by
 * [GenerateRecommendationsUseCase].
 */
class DietSuggestionGenerator @Inject constructor() {

    fun generate(analysis: DietAnalyzer.DietAnalysis): List<Recommendation> {
        val suggestions = mutableListOf<Recommendation>()
        when (analysis.goal) {
            DietGoal.LOSE_WEIGHT -> {
                if (analysis.highCalories && analysis.highCalorieItemNames.isNotEmpty()) {
                    val names = analysis.highCalorieItemNames.take(3)
                    suggestions += Recommendation(
                        type        = RecommendationType.DIET,
                        title       = "Reduce calorie intake",
                        body        = "Based on your goal to lose weight, consider reducing: ${names.joinToString()}. " +
                                      "These are high in calories relative to your 90-day average.",
                        productName = names.first(),
                    )
                }
                if (analysis.highSugar) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "High sugar detected",
                        body  = "Your 90-day diet contained ${analysis.totals.sugarG.toInt()} g of sugar. " +
                                "Consider swapping sugary items for lower-sugar alternatives.",
                    )
                }
            }
            DietGoal.GAIN_WEIGHT -> {
                if (analysis.lowProtein) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "Increase protein intake",
                        body  = "To support weight gain, aim for more protein-rich foods. " +
                                "Your 90-day average was ${analysis.totals.proteinG.toInt()} g/day.",
                    )
                }
            }
            DietGoal.EAT_HEALTHIER -> {
                if (analysis.highSaturatedFat) {
                    suggestions += Recommendation(
                        type  = RecommendationType.DIET,
                        title = "Reduce saturated fat",
                        body  = "Your 90-day diet was high in saturated fats (${analysis.totals.saturatedFatG.toInt()} g). " +
                                "Consider replacing with unsaturated fat sources.",
                    )
                }
            }
        }
        return suggestions
    }
}
