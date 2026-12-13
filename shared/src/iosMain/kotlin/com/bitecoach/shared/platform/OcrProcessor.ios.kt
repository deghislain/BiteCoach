package com.bitecoach.shared.platform

import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNImageRequestHandler
import platform.CoreImage.CIImage
import platform.Foundation.NSURL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * iOS actual for [OcrProcessor].
 * Uses the Apple Vision framework (`VNRecognizeTextRequest`) for on-device OCR.
 * Accuracy level is set to `.accurate`; this is slower but delivers parity with
 * ML Kit's on-device recognition quality.
 */
@OptIn(ExperimentalForeignApi::class)
actual class OcrProcessor {

    actual suspend fun extractText(imagePath: String): String =
        suspendCancellableCoroutine { cont ->
            val url   = NSURL.fileURLWithPath(imagePath)
            val image = CIImage.imageWithContentsOfURL(url)
                ?: return@suspendCancellableCoroutine cont.resume("")

            val request = VNRecognizeTextRequest { request, error ->
                if (error != null) {
                    cont.resumeWithException(Exception(error.localizedDescription))
                    return@VNRecognizeTextRequest
                }
                val observations = request?.results
                    ?.filterIsInstance<platform.Vision.VNRecognizedTextObservation>()
                    ?: emptyList()
                val text = observations.joinToString("\n") { obs ->
                    obs.topCandidates(1u).firstOrNull()?.string ?: ""
                }
                cont.resume(text)
            }
            request.recognitionLevel = platform.Vision.VNRequestTextRecognitionLevel.VNRequestTextRecognitionLevelAccurate

            val handler = VNImageRequestHandler(ciImage = image, options = emptyMap<Any?, Any?>())
            try {
                handler.performRequests(listOf(request), null)
            } catch (e: Exception) {
                cont.resumeWithException(e)
            }
        }
}
