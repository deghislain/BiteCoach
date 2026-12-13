/**
 * :shared — Kotlin Multiplatform module.
 *
 * Contains:
 *   - Domain models, repository interfaces, and use cases (commonMain)
 *   - Data layer implementations: SQLDelight, Ktor, Firebase KMP, Koin modules (commonMain)
 *   - Platform-specific expect/actual implementations (androidMain / iosMain)
 *
 * The existing :domain and :data modules are kept during migration; this module
 * is the migration target. Once all code is moved here, :domain and :data are removed.
 */

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    // alias(libs.plugins.sqldelight)  ← enable in Phase M2 once iOS targets are configured on macOS
    alias(libs.plugins.compose.compiler)
}

kotlin {
    // ── Android target ────────────────────────────────────────────────────────
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // ── iOS targets ───────────────────────────────────────────────────────────
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    // Produce a single universal XCFramework consumed by the Xcode project
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget> {
        binaries.framework {
            baseName   = "shared"
            isStatic   = true
        }
    }

    // ── Source sets ───────────────────────────────────────────────────────────
    sourceSets {

        // ── commonMain: all platform-agnostic code ────────────────────────────
        commonMain.dependencies {
            // Kotlin stdlib is included automatically

            // Coroutines
            implementation(libs.coroutines.core)

            // Serialization
            implementation(libs.kotlin.serialization)

            // SQLDelight — runtime + coroutine extensions
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.sqldelight.primitive.adapters)

            // Ktor — shared client core + content negotiation
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.neg)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)

            // Koin — DI
            implementation(libs.koin.core)

            // Firebase KMP (gitlive wrapper)
            implementation(libs.firebase.kmp.auth)
            implementation(libs.firebase.kmp.functions)

            // Multiplatform Settings (token secure storage interface)
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.no.arg)
        }

        // ── androidMain: Android-specific actual implementations ───────────────
        androidMain.dependencies {
            // Ktor CIO engine (JVM/Android)
            implementation(libs.ktor.client.cio)

            // SQLDelight Android driver
            implementation(libs.sqldelight.android)

            // Android Keystore + EncryptedSharedPrefs (SecureStorage actual)
            implementation(libs.security.crypto)

            // CameraX (openCamera actual)
            implementation(libs.camera.core)
            implementation(libs.camera.camera2)
            implementation(libs.camera.lifecycle)
            implementation(libs.camera.view)

            // ML Kit OCR (OcrProcessor actual)
            implementation(libs.mlkit.text.recognition)

            // WorkManager (BackgroundScheduler actual)
            implementation(libs.work.runtime)

            // Koin Android integration
            implementation(libs.koin.android)

            // The gitlive Firebase KMP SDK (declared in commonMain) pulls in the
            // native Firebase Android SDK transitively — no explicit BOM needed here.
        }

        // ── iosMain: iOS-specific actual implementations ───────────────────────
        // Guard with `matching` so the block is a no-op on Linux CI hosts where
        // iOS Kotlin/Native targets are not resolvable.
        matching { it.name == "iosMain" }.configureEach {
            dependencies {
                // Ktor Darwin engine (iOS/macOS)
                implementation(libs.ktor.client.darwin)

                // SQLDelight native driver (iOS)
                implementation(libs.sqldelight.native)
            }
        }

        // ── commonTest ────────────────────────────────────────────────────────
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }
    }
}

android {
    namespace  = "com.bitecoach.shared"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// SQLDelight configuration — uncomment together with the plugin in Phase M2
// (requires macOS to resolve iOS Kotlin/Native targets)
//
// sqldelight {
//     databases {
//         create("BiteCoachDatabase") {
//             packageName.set("com.bitecoach.db")
//             srcDirs.setFrom("src/commonMain/sqldelight")
//             generateAsync.set(true)
//         }
//     }
// }
