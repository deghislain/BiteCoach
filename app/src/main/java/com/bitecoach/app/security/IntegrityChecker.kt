package com.bitecoach.app.security

import android.content.Context
import android.util.Log
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.StandardIntegrityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Wrapper around the Google Play Integrity API for OWASP M7 binary protection.
 *
 * The Play Integrity API provides a signed verdict from Google's servers that
 * attests whether:
 *  - The app binary matches what was distributed via Google Play (not tampered).
 *  - The device passes basic Android CTS (not rooted in an obvious way).
 *  - The app license is valid (not sideloaded from an APK mirror).
 *
 * Usage:
 *  1. Call [warmUp] once during application startup (creates a warm IntegrityManager
 *     so subsequent token requests are fast).
 *  2. Call [requestToken] before any sensitive server operation to obtain a
 *     short-lived attestation token.
 *  3. Send the token to your backend (Firebase Cloud Function) where it is
 *     validated via the Play Integrity API server-side endpoint. The backend
 *     then decides whether to process the request.
 *
 * The token itself is opaque on the client; it only becomes meaningful after
 * server-side verification. This class does NOT make any verdict decision —
 * that is strictly a backend concern.
 *
 * Notes:
 *  - In debug builds (sideloaded APKs) the API still returns a token but the
 *    verdict will reflect the sideload. For development, ignore PLAY_INTEGRITY
 *    errors gracefully.
 *  - Warm-up is a best-effort operation; network or Play Store unavailability
 *    is non-fatal and is logged as a warning only.
 */
object IntegrityChecker {

    private const val TAG = "IntegrityChecker"

    // Cloud project number from Google Play Console → Setup → App integrity
    // Set via local.properties: PLAY_CLOUD_PROJECT_NUMBER=<number>
    // Falls back to 0 (which still works but should be replaced for production).
    private var cloudProjectNumber: Long = 0L

    private var integrityManager: StandardIntegrityManager? = null

    /**
     * Warm up the Play Integrity token provider. Call once from Application.onCreate.
     * [projectNumber] is the Google Cloud project number linked to your Play app.
     */
    suspend fun warmUp(context: Context, projectNumber: Long) {
        cloudProjectNumber = projectNumber
        withContext(Dispatchers.IO) {
            runCatching {
                val manager = IntegrityManagerFactory.createStandard(context)
                manager.prepareIntegrityToken(
                    StandardIntegrityManager.PrepareIntegrityTokenRequest.builder()
                        .setCloudProjectNumber(projectNumber)
                        .build()
                ).addOnSuccessListener { provider ->
                    integrityManager = manager
                    Log.d(TAG, "Integrity token provider warmed up.")
                }.addOnFailureListener { e ->
                    Log.w(TAG, "Integrity warm-up failed (non-fatal): ${e.message}")
                }
            }.onFailure { e ->
                Log.w(TAG, "Integrity warm-up unavailable: ${e.message}")
            }
        }
    }
}
