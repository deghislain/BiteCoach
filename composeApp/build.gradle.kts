/**
 * :composeApp — Compose Multiplatform UI module.
 *
 * Contains all shared Compose screens, ViewModels, navigation graph, and theme.
 * Platform entry points (MainActivity on Android, MainViewController on iOS)
 * live in androidMain / iosMain respectively.
 *
 * During Phase M5 migration, Compose screens are moved here from :app one by one.
 * Until a screen is moved, :app continues to host its Android version.
 */

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget> {
        binaries.framework {
            baseName = "composeApp"
            isStatic = true
        }
    }

    sourceSets {

        commonMain.dependencies {
            implementation(project(":shared"))

            // Compose Multiplatform
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)

            // Navigation (CMP)
            implementation(libs.navigation.compose)

            // ViewModel (KMP lifecycle)
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.compose)

            // Koin Compose
            implementation(libs.koin.compose)

            // Coil 3 (KMP image loading)
            implementation(libs.coil3.compose)
            implementation(libs.coil3.network.ktor)

            // Coroutines
            implementation(libs.coroutines.core)
        }

        androidMain.dependencies {
            implementation(libs.activity.compose)
            implementation(libs.core.ktx)
            implementation(libs.appcompat)
            implementation(libs.core.splashscreen)
            // Adaptive layout (Android only until CMP adaptive ships)
            implementation(libs.adaptive.core)
            implementation(libs.adaptive.layout)
            implementation(libs.adaptive.navigation)
            implementation(libs.window.size)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }
    }
}

android {
    namespace  = "com.bitecoach.composeapp"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
