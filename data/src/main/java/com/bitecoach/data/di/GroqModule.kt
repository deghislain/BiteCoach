package com.bitecoach.data.di

import com.bitecoach.data.network.GroqApiService
import com.bitecoach.data.network.GroqInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Named
import javax.inject.Singleton

/**
 * Hilt module that wires up a dedicated [OkHttpClient] + [Retrofit] instance
 * for the Groq API, completely separate from the Firebase Cloud Functions
 * client configured in [NetworkModule].
 *
 * API key flow:
 *  1. Set `GROQ_API_KEY=gsk_...` in `gradle.properties` (never commit it).
 *  2. The key is injected into [BuildConfig.GROQ_API_KEY] via `buildConfigField`
 *     declared in `app/build.gradle.kts` and `data/build.gradle.kts`.
 *  3. [provideGroqApiKey] surfaces it as a named String binding.
 *  4. [GroqInterceptor] attaches it to every request as `Authorization: Bearer`.
 */
@Module
@InstallIn(SingletonComponent::class)
object GroqModule {

    private const val GROQ_BASE_URL = "https://api.groq.com/openai/v1/"

    /**
     * Exposes the API key (read from BuildConfig) as a named Hilt binding.
     * The actual value is set by `buildConfigField` in the data module's
     * `build.gradle.kts` — see the comment there for how to supply the key.
     */
    @Provides
    @Named("groqApiKey")
    fun provideGroqApiKey(): String =
        com.bitecoach.data.BuildConfig.GROQ_API_KEY

    @Provides
    @Singleton
    @Named("groqOkHttpClient")
    fun provideGroqOkHttpClient(
        groqInterceptor: GroqInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(groqInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        // Groq LLM responses can be slow for long prompts; keep timeouts generous
        // but bounded so a stalled request doesn't block the coroutine forever.
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @Named("groqRetrofit")
    fun provideGroqRetrofit(
        @Named("groqOkHttpClient") client: OkHttpClient,
        json: Json,                       // reuses the Json singleton from NetworkModule
    ): Retrofit = Retrofit.Builder()
        .baseUrl(GROQ_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideGroqApiService(
        @Named("groqRetrofit") retrofit: Retrofit,
    ): GroqApiService = retrofit.create(GroqApiService::class.java)
}
