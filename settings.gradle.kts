pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // SQLCipher for Android
        maven { url = uri("https://www.zetetic.net/maven/releases/") }
    }
}

rootProject.name = "BiteCoach"

include(":app")
include(":core:ui")
include(":core:common")
include(":data")
include(":domain")
// KMP modules (Phase M0)
include(":shared")
include(":composeApp")
