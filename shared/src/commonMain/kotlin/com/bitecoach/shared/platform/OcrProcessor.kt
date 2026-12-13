package com.bitecoach.shared.platform

/**
 * Platform-specific OCR processor.
 *
 * Android actual — ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
 * iOS actual     — Apple Vision framework (`VNRecognizeTextRequest`).
 *
 * Both platforms deliver the raw OCR string; the pure-Kotlin `NutritionParser`
 * in commonMain processes that string identically on both platforms.
 *
 * @param imagePath Absolute file-system path to the captured JPEG/PNG image.
 * @return Raw OCR text, or an empty string if recognition produced no output.
 */
expect class OcrProcessor() {
    suspend fun extractText(imagePath: String): String
}
