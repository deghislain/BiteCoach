package com.bitecoach.data.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionParserTest {

    // ── Happy paths ───────────────────────────────────────────────────────────

    @Test
    fun `parse typical UK label returns correct values`() {
        val ocr = """
            Nutrition Information
            Typical values per 100g  Per serving (30g)
            Energy        1500 kJ / 357 kcal   450 kJ / 107 kcal
            Fat                12.5 g           3.8 g
            of which Saturates  3.2 g           1.0 g
            Carbohydrate        52.0 g          15.6 g
            of which Sugars     18.0 g           5.4 g
            Fibre                4.1 g           1.2 g
            Protein              8.3 g           2.5 g
            Salt                 0.4 g           0.1 g
        """.trimIndent()

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(357.0, result!!.calories, 2.0)
        assertEquals(12.5, result.fatG, 0.1)
        assertEquals(3.2, result.saturatedFatG, 0.1)
        assertEquals(52.0, result.carbsG, 0.1)
        assertEquals(18.0, result.sugarG, 0.1)
        assertEquals(4.1, result.fibreG, 0.1)
        assertEquals(8.3, result.proteinG, 0.1)
        assertEquals(0.4, result.saltG, 0.01)
    }

    @Test
    fun `parse label with kJ only converts to kcal`() {
        val ocr = "Energy 2093 kJ\nFat 10.0 g\nProtein 5.0 g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        // 2093 kJ ÷ 4.184 ≈ 500 kcal
        assertEquals(500.0, result!!.calories, 5.0)
    }

    @Test
    fun `parse label with comma decimal separator`() {
        val ocr = "Calories 250 kcal\nFat 8,5 g\nProtein 12,0 g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(250.0, result!!.calories, 1.0)
        assertEquals(8.5, result.fatG, 0.1)
        assertEquals(12.0, result.proteinG, 0.1)
    }

    @Test
    fun `parse label with US style calories keyword`() {
        val ocr = "Calories 180\nTotal Fat 7g\nTotal Carbohydrate 22g\nProtein 4g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(180.0, result!!.calories, 1.0)
        assertEquals(7.0, result.fatG, 0.1)
    }

    @Test
    fun `parse with serving size extracts it`() {
        val ocr = "Serving size 30 g\nCalories 110 kcal\nProtein 3 g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(30.0, result!!.servingSizeG, 0.1)
    }

    @Test
    fun `parse defaults serving size to 100 when not found`() {
        val ocr = "Calories 200 kcal\nFat 5 g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(100.0, result!!.servingSizeG, 0.1)
    }

    // ── Edge / failure cases ──────────────────────────────────────────────────

    @Test
    fun `parse blank text returns null`() {
        assertNull(NutritionParser.parse(""))
        assertNull(NutritionParser.parse("   "))
    }

    @Test
    fun `parse text with no nutrition data returns null`() {
        // No recognisable numbers → all zero → should be null (no data found)
        val result = NutritionParser.parse("Product name: Cheese\nIngredients: milk, salt")
        assertNull(result)
    }

    @Test
    fun `parse case-insensitive keywords`() {
        val ocr = "CALORIES 320 KCAL\nFAT 14 G\nPROTEIN 9 G"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(320.0, result!!.calories, 1.0)
    }

    @Test
    fun `parse handles zero fat gracefully`() {
        val ocr = "Energy 90 kcal\nFat 0.0 g\nProtein 1 g"

        val result = NutritionParser.parse(ocr)

        assertNotNull(result)
        assertEquals(0.0, result!!.fatG, 0.0)
    }
}
