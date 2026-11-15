package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.model.RecommendationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DietAnalyzerTest {

    private lateinit var analyzer: DietAnalyzer
    private lateinit var generator: DietSuggestionGenerator

    @Before
    fun setUp() {
        analyzer  = DietAnalyzer()
        generator = DietSuggestionGenerator()
    }

    // ── DietAnalyzer tests ────────────────────────────────────────────────────

    @Test
    fun `empty items list produces zero totals`() {
        val analysis = analyzer.analyze(DietGoal.EAT_HEALTHIER, emptyList())

        assertEquals(0.0, analysis.totals.calories, 0.0)
        assertEquals(0.0, analysis.totals.sugarG, 0.0)
        assertEquals(0.0, analysis.totals.proteinG, 0.0)
        // highCalories / highSugar / highSaturatedFat must be false (zero < threshold)
        assertFalse(analysis.highCalories)
        assertFalse(analysis.highSugar)
        assertFalse(analysis.highSaturatedFat)
        // lowProtein is intentionally true for zero items (0 < threshold)
        assertTrue(analysis.lowProtein)
        assertTrue(analysis.highCalorieItemNames.isEmpty())
    }

    @Test
    fun `highCalories flag set when total calories exceed threshold`() {
        // 181_001 kcal total → exceeds 180_000 threshold
        val items = listOf(itemWithCalories(181_001.0))

        val analysis = analyzer.analyze(DietGoal.LOSE_WEIGHT, items)

        assertTrue(analysis.highCalories)
    }

    @Test
    fun `highCalories flag not set when total calories below threshold`() {
        val items = listOf(itemWithCalories(100.0))

        val analysis = analyzer.analyze(DietGoal.LOSE_WEIGHT, items)

        assertFalse(analysis.highCalories)
    }

    @Test
    fun `highSugar flag set when sugar exceeds threshold`() {
        val items = listOf(itemWithSugar(8_200.0))

        val analysis = analyzer.analyze(DietGoal.LOSE_WEIGHT, items)

        assertTrue(analysis.highSugar)
    }

    @Test
    fun `lowProtein flag set when protein below threshold`() {
        val items = listOf(itemWithProtein(1_000.0))   // below 4_500 threshold

        val analysis = analyzer.analyze(DietGoal.GAIN_WEIGHT, items)

        assertTrue(analysis.lowProtein)
    }

    @Test
    fun `lowProtein flag not set when protein meets threshold`() {
        val items = listOf(itemWithProtein(5_000.0))

        val analysis = analyzer.analyze(DietGoal.GAIN_WEIGHT, items)

        assertFalse(analysis.lowProtein)
    }

    @Test
    fun `highSaturatedFat flag set when sat fat exceeds threshold`() {
        val items = listOf(itemWithSatFat(2_000.0))

        val analysis = analyzer.analyze(DietGoal.EAT_HEALTHIER, items)

        assertTrue(analysis.highSaturatedFat)
    }

    @Test
    fun `highCalorieItemNames lists products with per-serving calories above 300`() {
        val highCal = itemWithCalories(350.0, productName = "Chocolate Cake")
        val lowCal  = itemWithCalories(50.0,  productName = "Salad")
        val items   = listOf(highCal, lowCal)

        val analysis = analyzer.analyze(DietGoal.LOSE_WEIGHT, items)

        assertTrue(analysis.highCalorieItemNames.contains("Chocolate Cake"))
        assertFalse(analysis.highCalorieItemNames.contains("Salad"))
    }

    @Test
    fun `nutrition totals multiply by qtyOrdered`() {
        val item = makeItem(
            productName = "Butter",
            nutrition   = NutritionFacts(fatG = 10.0),
            qty         = 3,
        )

        val analysis = analyzer.analyze(DietGoal.EAT_HEALTHIER, listOf(item))

        assertEquals(30.0, analysis.totals.fatG, 0.001)
    }

    @Test
    fun `items without nutritionFacts are skipped in aggregation`() {
        val item = makeItem(
            productName = "Mystery Item",
            nutrition   = null,
            qty         = 1,
        )

        val analysis = analyzer.analyze(DietGoal.EAT_HEALTHIER, listOf(item))

        assertEquals(0.0, analysis.totals.calories, 0.0)
    }

    // ── DietSuggestionGenerator tests ────────────────────────────────────────

    @Test
    fun `LOSE_WEIGHT - high calories with named items produces calorie card`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal                 = DietGoal.LOSE_WEIGHT,
            totals               = NutritionFacts(calories = 200_000.0),
            highCalories         = true,
            highCalorieItemNames = listOf("Cake"),
        )

        val recs = generator.generate(analysis)

        assertEquals(1, recs.size)
        assertEquals(RecommendationType.DIET, recs.first().type)
        assertTrue(recs.first().title.contains("calorie", ignoreCase = true))
    }

    @Test
    fun `LOSE_WEIGHT - high calories but no named items produces no calorie card`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal                 = DietGoal.LOSE_WEIGHT,
            totals               = NutritionFacts(calories = 200_000.0),
            highCalories         = true,
            highCalorieItemNames = emptyList(),
        )

        val recs = generator.generate(analysis)

        assertTrue(recs.none { it.title.contains("calorie", ignoreCase = true) })
    }

    @Test
    fun `LOSE_WEIGHT - high sugar produces sugar card`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal     = DietGoal.LOSE_WEIGHT,
            totals   = NutritionFacts(sugarG = 9_000.0),
            highSugar = true,
        )

        val recs = generator.generate(analysis)

        assertTrue(recs.any { it.title.contains("sugar", ignoreCase = true) })
    }

    @Test
    fun `GAIN_WEIGHT - low protein produces protein card`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal       = DietGoal.GAIN_WEIGHT,
            totals     = NutritionFacts(proteinG = 1_000.0),
            lowProtein = true,
        )

        val recs = generator.generate(analysis)

        assertTrue(recs.any { it.title.contains("protein", ignoreCase = true) })
    }

    @Test
    fun `EAT_HEALTHIER - high saturated fat produces sat-fat card`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal             = DietGoal.EAT_HEALTHIER,
            totals           = NutritionFacts(saturatedFatG = 2_000.0),
            highSaturatedFat = true,
        )

        val recs = generator.generate(analysis)

        assertTrue(recs.any { it.title.contains("saturated", ignoreCase = true) })
    }

    @Test
    fun `no flags set produces no suggestions`() {
        val analysis = DietAnalyzer.DietAnalysis(
            goal   = DietGoal.EAT_HEALTHIER,
            totals = NutritionFacts(),
        )

        val recs = generator.generate(analysis)

        assertTrue(recs.isEmpty())
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun itemWithCalories(kcal: Double, productName: String = "Product"): ListItem =
        makeItem(productName, NutritionFacts(calories = kcal), 1)

    private fun itemWithSugar(grams: Double): ListItem =
        makeItem("Product", NutritionFacts(sugarG = grams), 1)

    private fun itemWithProtein(grams: Double): ListItem =
        makeItem("Product", NutritionFacts(proteinG = grams), 1)

    private fun itemWithSatFat(grams: Double): ListItem =
        makeItem("Product", NutritionFacts(saturatedFatG = grams), 1)

    private fun makeItem(productName: String, nutrition: NutritionFacts?, qty: Int): ListItem {
        val product = Product(
            userId        = "uid-test",
            name          = productName,
            price         = 1.0,
            storeName     = "TestStore",
            quantity      = "100 g",
            nutritionFacts = nutrition,
        )
        val list = GroceryList(id = 1L, userId = "uid-test", name = "List", createdDate = 0L)
        return ListItem(listId = list.id, product = product, qtyOrdered = qty)
    }
}
