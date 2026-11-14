package com.bitecoach.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bitecoach.app.navigation.BiteCoachNavGraph
import com.bitecoach.app.navigation.Screen
import com.bitecoach.core.ui.theme.BiteCoachTheme
import com.bitecoach.domain.repository.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /**
     * Injected here (not via a ViewModel) because the start-destination
     * decision must be made synchronously before the first Compose frame —
     * before any ViewModel scope exists.
     */
    @Inject lateinit var authRepository: AuthRepository

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // installSplashScreen() MUST be called before super.onCreate so the
        // SplashScreen API can intercept the initial window draw and prevent
        // the black frame that appeared with the old legacy theme.
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Choose start destination once — if the user is already logged in,
        // skip the Login screen entirely and go straight to GroceryLists.
        val startDestination = if (authRepository.isLoggedIn()) {
            Screen.GroceryLists.route
        } else {
            Screen.Login.route
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            BiteCoachTheme {
                BiteCoachNavGraph(
                    windowSizeClass    = windowSizeClass,
                    startDestination   = startDestination,
                )
            }
        }
    }
}
