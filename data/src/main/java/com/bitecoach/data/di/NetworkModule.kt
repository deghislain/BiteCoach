package com.bitecoach.data.di

import com.bitecoach.data.BuildConfig
import com.bitecoach.data.network.AuthInterceptor
import com.bitecoach.data.network.BiteCoachApiService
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
import javax.inject.Singleton

/**
 * TLS certificate pinning for Firebase Cloud Functions.
 *
 * Pins are SPKI SHA-256 hashes. Two entries are provided:
 *  Pin 1 — Google Trust Services GTS Root R1 (long-lived root, stable across rotations)
 *  Pin 2 — GTS CA 1C3 intermediate (current intermediate as of 2024-Q4)
 *
 * To refresh pins:
 *   openssl s_client -connect us-central1-bitecoach.cloudfunctions.net:443 2>/dev/null | \
 *     openssl x509 -pubkey -noout | \
 *     openssl pkey -pubin -outform DER | \
 *     openssl dgst -sha256 -binary | base64
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL            = "https://us-central1-bitecoach.cloudfunctions.net/"
    private const val CLOUD_FUNCTION_HOST = "us-central1-bitecoach.cloudfunctions.net"

    /**
     * SPKI SHA-256 pins for Google Cloud Functions (*.cloudfunctions.net).
     * Pin 1 — GTS Root R1 (root, very stable)
     * Pin 2 — GTS CA 1C3 (current intermediate, refresh yearly)
     */
    private val CLOUD_FUNCTION_PINS = arrayOf(
        "sha256/hxqRlPTu1bMS/0DITB1SSu0vd4u/8l8TjPgfaAp63Xs=",  // GTS Root R1
        "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=",  // GTS CA 1C3 intermediate
    )

    @Provides @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    @Provides @Singleton
    fun provideCertificatePinner(): CertificatePinner =
        CertificatePinner.Builder()
            .apply { CLOUD_FUNCTION_PINS.forEach { pin -> add(CLOUD_FUNCTION_HOST, pin) } }
            .build()

    @Provides @Singleton
    fun provideOkHttpClient(
        certificatePinner: CertificatePinner,
        authInterceptor: AuthInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            // NONE in release — BASIC logs URLs only, never headers or bodies which
            // would expose the Authorization token and user PII. (OWASP M9 / M6)
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                    else                   HttpLoggingInterceptor.Level.NONE
        })
        .build()

    @Provides @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides @Singleton
    fun provideApiService(retrofit: Retrofit): BiteCoachApiService =
        retrofit.create(BiteCoachApiService::class.java)
}
