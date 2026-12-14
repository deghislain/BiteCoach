import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
}

// Load local.properties once at script scope — avoids Kotlin DSL receiver-shadowing
// issues with java.util.Properties() inside android {} / signingConfigs {} lambdas.
val localProps = Properties().also { props ->
    rootProject.file("local.properties").takeIf { it.exists() }
        ?.inputStream()?.use { props.load(it) }
}

android {
    namespace  = "com.bitecoach.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.bitecoach.app"
        minSdk        = libs.versions.minSdk.get().toInt()
        targetSdk     = libs.versions.targetSdk.get().toInt()
        versionCode   = 1
        versionName   = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Package all four ABIs so the app works on both arm64 physical devices
        // and x86_64 emulators. Without this, SQLCipher's libsqlcipher.so is not
        // found on x86_64 emulators and throws UnsatisfiedLinkError at startup.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        }

        // Groq API key — read from gradle.properties or local.properties.
        buildConfigField(
            "String",
            "GROQ_API_KEY",
            "\"${project.findProperty("GROQ_API_KEY") ?: ""}\"",
        )

        // Play Integrity cloud project number.
        // Set PLAY_CLOUD_PROJECT_NUMBER=<number> in local.properties (never commit).
        buildConfigField(
            "long",
            "PLAY_CLOUD_PROJECT_NUMBER",
            "${project.findProperty("PLAY_CLOUD_PROJECT_NUMBER") ?: 0L}L",
        )
    }

    signingConfigs {
        // Release signing uses a keystore whose path and credentials are read from
        // local.properties (gitignored). Never hardcode keystore credentials here.
        // Required keys in local.properties:
        //   RELEASE_STORE_FILE     = /path/to/release.jks
        //   RELEASE_STORE_PASSWORD = <storePassword>
        //   RELEASE_KEY_ALIAS      = <keyAlias>
        //   RELEASE_KEY_PASSWORD   = <keyPassword>
        create("release") {
            storeFile     = localProps.getProperty("RELEASE_STORE_FILE")?.let { file(it) }
            storePassword = localProps.getProperty("RELEASE_STORE_PASSWORD") ?: ""
            keyAlias      = localProps.getProperty("RELEASE_KEY_ALIAS") ?: ""
            keyPassword   = localProps.getProperty("RELEASE_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable         = true
        }
        release {
            isMinifyEnabled   = true
            isShrinkResources = true
            isDebuggable      = false
            signingConfig     = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose      = true
        buildConfig  = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":core:ui"))
    implementation(project(":core:common"))

    // Play Integrity API — tamper, root, and loader detection (OWASP M7)
    implementation("com.google.android.play:integrity:1.4.0")

    // AppCompat (required for Theme.AppCompat which Compose + enableEdgeToEdge needs)
    implementation(libs.appcompat)
    // SplashScreen compat — eliminates the black window before first Compose frame
    implementation(libs.core.splashscreen)

    // Core
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.navigation.compose)
    // Adaptive layout (tablets / foldables)
    implementation(libs.adaptive.core)
    implementation(libs.adaptive.layout)
    implementation(libs.adaptive.navigation)
    implementation(libs.window.size)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // WorkManager + Hilt-Work
    implementation(libs.work.runtime)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.messaging)

    // Coil
    implementation(libs.coil.compose)

    // Debug
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.work.testing)
}
