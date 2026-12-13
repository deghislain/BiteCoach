package com.bitecoach.data.network

import com.bitecoach.data.security.SecureTokenStore
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.Response
import java.net.HttpURLConnection
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp [Interceptor] that attaches the current Firebase ID token as a
 * `Authorization: Bearer <token>` header on every outgoing request.
 *
 * Token refresh strategy (OWASP M3):
 *  1. The stored token is attached to the outgoing request.
 *  2. If the server returns HTTP 401, Firebase is asked to force-refresh the
 *     token (which triggers a round-trip to Firebase Auth to get a fresh JWT).
 *  3. The new token is persisted and the original request is retried once.
 *  4. If the refreshed request still returns 401, the response is passed through
 *     so the caller can handle it (e.g. navigate to login).
 *
 * This prevents silent failures when the app has been running long enough for
 * the ID token (1-hour lifetime) to expire while the user is mid-session.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val secureTokenStore: SecureTokenStore,
    private val firebaseAuth: FirebaseAuth,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token   = secureTokenStore.getIdToken()
        val request = buildRequest(chain, token)
        val response = chain.proceed(request)

        // If the server rejects with 401, force-refresh the Firebase ID token
        // and retry the request exactly once with the fresh token.
        if (response.code == HttpURLConnection.HTTP_UNAUTHORIZED) {
            response.close()
            val freshToken = refreshToken() ?: return chain.proceed(buildRequest(chain, null))
            return chain.proceed(buildRequest(chain, freshToken))
        }
        return response
    }

    private fun buildRequest(chain: Interceptor.Chain, token: String?) =
        if (token != null) {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }

    /**
     * Asks Firebase to force-refresh the current user's ID token and stores
     * the result in [SecureTokenStore]. Returns null if no user is signed in
     * or if the refresh fails (e.g. network unavailable).
     */
    private fun refreshToken(): String? = runBlocking {
        runCatching {
            val user = firebaseAuth.currentUser ?: return@runCatching null
            val result = user.getIdToken(/* forceRefresh= */ true).await()
            val fresh = result.token ?: return@runCatching null
            secureTokenStore.saveIdToken(fresh)
            fresh
        }.getOrNull()
    }
}
