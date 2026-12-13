package com.bitecoach.data.di

import com.bitecoach.data.BuildConfig
import com.bitecoach.data.network.GroqApiService
import com.bitecoach.data.network.GroqInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.CertificatePinner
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
 *
 * TLS pinning:
 *  Pins are SPKI SHA-256 hashes for api.groq.com. Two pins are provided
 *  (leaf + backup intermediate) so a certificate rotation by Groq does not
 *  immediately break the app. Rotate pins via a forced app update or remote
 *  config whenever Groq renews their certificate.
 *
 *  To obtain fresh pins:
 *    openssl s_client -connect api.groq.com:443 2>/dev/null | \
 *      openssl x509 -pubkey -noout | \
 *      openssl pkey -pubin -outform DER | \
 *      openssl dgst -sha256 -binary | base64
 */
@Module
@InstallIn(SingletonComponent::class)
object GroqModule {

    private const val GROQ_BASE_URL  = "https://api.groq.com/openai/v1/"
    private const val GROQ_HOST      = "api.groq.com"

    /**
     * SPKI SHA-256 pins for [GROQ_HOST].
     *
     * Pin 1 — leaf certificate (rotate when Groq renews).
     * Pin 2 — intermediate backup.
     *
     * Values verified 2026-Q4. Refresh on [javax.net.ssl.SSLPeerUnverifiedException].
     */
    private val GROQ_PINS = arrayOf(
        "sha256/VAhhmgRhcyidm9PffLknPRCkDTsChDKpiLCVxnQ0HC4=",  // leaf (verified 2026-Q4)
        "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=",  // intermediate backup
    )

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
    @Named("groqCertificatePinner")
    fun provideGroqCertificatePinner(): CertificatePinner =
        CertificatePinner.Builder()
            .apply { GROQ_PINS.forEach { pin -> add(GROQ_HOST, pin) } }
            .build()

    @Provides
    @Singleton
    @Named("groqOkHttpClient")
    fun provideGroqOkHttpClient(
        groqInterceptor: GroqInterceptor,
        @Named("groqCertificatePinner") certificatePinner: CertificatePinner,
    ): OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .addInterceptor(groqInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            // NONE in release — prevents the Groq API key (Authorization header)
            // and user chat content from appearing in device logs. (OWASP M6 / M9)
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                    else                   HttpLoggingInterceptor.Level.NONE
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
