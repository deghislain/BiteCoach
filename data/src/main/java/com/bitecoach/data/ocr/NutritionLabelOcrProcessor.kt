package com.bitecoach.data.ocr

import android.net.Uri
import com.bitecoach.domain.model.NutritionFacts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Uses ML Kit on-device text recognition to extract nutrition facts
 * from a photo of a product label.
 *
 * Call [extractFromUri] on a background dispatcher (IO).
 */
class NutritionLabelOcrProcessor @Inject constructor() {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Returns parsed [NutritionFacts] or null if recognition failed / data not found.
     */
    suspend fun extractFromUri(uri: Uri, context: android.content.Context): NutritionFacts? {
        val image = InputImage.fromFilePath(context, uri)
        val text  = runTextRecognition(image)
        return NutritionParser.parse(text)
    }

    private suspend fun runTextRecognition(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result.text) }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }
}

/**
 * Rule-based parser that extracts common nutrition values from OCR output.
 * Handles both "per 100g" and "per serving" labels.
 */
object NutritionParser {

    // Regex patterns for common nutrition-label formats
    private val CALORIES_RE       = Regex("""(?i)(energy|calories)[^\d]*(\d+[\.,]?\d*)\s*(kcal|cal|kj)?""")
    private val FAT_TOTAL_RE      = Regex("""(?i)fat[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val SAT_FAT_RE        = Regex("""(?i)(saturated|of which saturates)[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val CARBS_RE          = Regex("""(?i)(carbohydrate|carbs)[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val SUGAR_RE          = Regex("""(?i)(of which sugars|sugars)[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val FIBRE_RE          = Regex("""(?i)(fibre|fiber|dietary fiber)[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val PROTEIN_RE        = Regex("""(?i)protein[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val SALT_RE           = Regex("""(?i)salt[^\d]*(\d+[\.,]?\d*)\s*g""")
    private val SERVING_SIZE_RE   = Regex("""(?i)serving size[^\d]*(\d+[\.,]?\d*)\s*g""")

    fun parse(ocrText: String): NutritionFacts? {
        if (ocrText.isBlank()) return null
        val normalised = ocrText.replace(",", ".")

        fun firstDouble(re: Regex, groupIndex: Int = 1): Double =
            re.find(normalised)?.groupValues?.getOrNull(groupIndex)?.toDoubleOrNull() ?: 0.0

        // Try kJ → kcal conversion if needed
        val calMatch = CALORIES_RE.find(normalised)
        val rawCal   = calMatch?.groupValues?.getOrNull(2)?.toDoubleOrNull() ?: 0.0
        val unit     = calMatch?.groupValues?.getOrNull(3)?.lowercase() ?: ""
        val calories = if (unit == "kj") rawCal / 4.184 else rawCal

        return NutritionFacts(
            calories      = calories,
            fatG          = firstDouble(FAT_TOTAL_RE),
            saturatedFatG = firstDouble(SAT_FAT_RE, 2),
            carbsG        = firstDouble(CARBS_RE, 2),
            sugarG        = firstDouble(SUGAR_RE, 2),
            fibreG        = firstDouble(FIBRE_RE, 2),
            proteinG      = firstDouble(PROTEIN_RE),
            saltG         = firstDouble(SALT_RE),
            servingSizeG  = firstDouble(SERVING_SIZE_RE).takeIf { it > 0.0 } ?: 100.0,
        ).takeIf { it.calories > 0.0 || it.fatG > 0.0 || it.proteinG > 0.0 || it.carbsG > 0.0 }
    }
}
