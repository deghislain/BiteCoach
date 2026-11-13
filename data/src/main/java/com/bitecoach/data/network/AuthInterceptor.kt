package com.bitecoach.data.network

import com.bitecoach.data.security.SecureTokenStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp [Interceptor] that attaches the current Firebase ID token as a
 * `Authorization: Bearer <token>` header on every outgoing request.
 *
 * The token is read from [SecureTokenStore] (EncryptedSharedPreferences).
 * If no token is present (unauthenticated state), the request is forwarded
 * without the header so Firebase Cloud Functions can return a 401 clearly.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val secureTokenStore: SecureTokenStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token   = secureTokenStore.getIdToken()
        val request = if (token != null) {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        return chain.proceed(request)
    }
}
