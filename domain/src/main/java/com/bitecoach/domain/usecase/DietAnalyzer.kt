package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import javax.inject.Inject

/**
 * Task 4.2 — Compares aggregated 90-day nutrition totals against per-goal
 * thresholds and produces a [DietAnalysis] summary with any exceeded signals.
 *
 * Thresholds are expressed in absolute totals over the whole window (90 days).
 */
class DietAnalyzer @Inject constructor() {

    /** Signals that exceeded a threshold for a given [DietGoal]. */
    data class DietAnalysis(
        val goal: DietGoal,
        val totals: NutritionFacts,
        val highCalories: Boolean = false,
        val highSugar: Boolean = false,
        val lowProtein: Boolean = false,
        val highSaturatedFat: Boolean = false,
        /** Names of items whose per-serving calories exceed [PER_ITEM_CALORIE_ALERT] kcal. */
        val highCalorieItemNames: List<String> = emptyList(),
    )

    fun analyze(goal: DietGoal, items: List<ListItem>): DietAnalysis {
        val totals = items.aggregateNutrition()

        val highCalItems = items
            .filter { (it.product.nutritionFacts?.calories ?: 0.0) > PER_ITEM_CALORIE_ALERT }
            .map { it.product.name }
            .distinct()

        return DietAnalysis(
            goal              = goal,
            totals            = totals,
            highCalories      = totals.calories > CALORIE_THRESHOLD_LOSE,
            highSugar         = totals.sugarG > SUGAR_THRESHOLD_G,
            lowProtein        = totals.proteinG < PROTEIN_THRESHOLD_G,
            highSaturatedFat  = totals.saturatedFatG > SAT_FAT_THRESHOLD_G,
            highCalorieItemNames = highCalItems,
        )
    }

    private fun List<ListItem>.aggregateNutrition(): NutritionFacts {
        var cal = 0.0; var fat = 0.0; var sat = 0.0
        var sugar = 0.0; var prot = 0.0; var carbs = 0.0
        forEach { item ->
            val n = item.product.nutritionFacts ?: return@forEach
            val factor = item.qtyOrdered.toDouble()
            cal   += n.calories        * factor
            fat   += n.fatG            * factor
            sat   += n.saturatedFatG   * factor
            sugar += n.sugarG          * factor
            prot  += n.proteinG        * factor
            carbs += n.carbsG          * factor
        }
        return NutritionFacts(
            calories      = cal,
            fatG          = fat,
            saturatedFatG = sat,
            sugarG        = sugar,
            proteinG      = prot,
            carbsG        = carbs,
        )
    }

    companion object {
        /** kcal over 90 days ≈ 2 000/day */
        const val CALORIE_THRESHOLD_LOSE = 180_000.0
        /** 90 g/day × 90 days */
        const val SUGAR_THRESHOLD_G = 8_100.0
        /** 50 g/day × 90 days */
        const val PROTEIN_THRESHOLD_G = 4_500.0
        /** 20 g/day × 90 days */
        const val SAT_FAT_THRESHOLD_G = 1_800.0
        /** per-serving alert for individual products */
        const val PER_ITEM_CALORIE_ALERT = 300.0
    }
}
