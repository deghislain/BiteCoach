# BiteCoach — ProGuard / R8 rules

# ── Kotlin ────────────────────────────────────────────────────────────────────
-keepclassmembers class **$DefaultImpls { *; }
-dontwarn kotlin.**

# ── Coroutines ────────────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# ── Hilt / Dagger ─────────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }

# ── Room ─────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# ── Kotlin Serialization ──────────────────────────────────────────────────────
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.bitecoach.**$$serializer { *; }
-keepclassmembers class com.bitecoach.** {
    *** Companion;
}
-keepclasseswithmembers class com.bitecoach.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ── Firebase ──────────────────────────────────────────────────────────────────
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# ── ML Kit ────────────────────────────────────────────────────────────────────
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# ── OkHttp / Retrofit ────────────────────────────────────────────────────────
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
# Keep CertificatePinner so TLS pinning is not stripped by R8
-keep class okhttp3.CertificatePinner { *; }
-keep class okhttp3.CertificatePinner$Builder { *; }

# ── Groq API DTOs (kotlinx.serialization + Retrofit) ─────────────────────────
# The @Serializable annotated data classes in the Groq network layer must be
# kept so their serializers survive R8 shrinking.
-keep @kotlinx.serialization.Serializable class com.bitecoach.data.network.dto.** { *; }
-keepclassmembers class com.bitecoach.data.network.dto.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# ── SQLCipher ────────────────────────────────────────────────────────────────
-keep class net.sqlcipher.** { *; }
-dontwarn net.sqlcipher.**

# ── Security: strip logging in release ───────────────────────────────────────
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
