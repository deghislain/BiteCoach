package com.bitecoach.data.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * OkHttp [Interceptor] that attaches the Groq API key as an
 * `Authorization: Bearer <key>` header on every Groq request.
 *
 * The key is injected via Hilt's `@Named("groqApiKey")` qualifier so it
 * can be sourced from [BuildConfig.GROQ_API_KEY] without polluting the
 * general [AuthInterceptor] used for Firebase Cloud Function calls.
 */
@Singleton
class GroqInterceptor @Inject constructor(
    @Named("groqApiKey") private val apiKey: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer $apiKey")
            .build()
        return chain.proceed(request)
    }
}
