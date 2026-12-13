package com.bitecoach.composeapp

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.os.Bundle

/**
 * Android entry point for the :composeApp module.
 *
 * During Phase M5 this will replace the existing [com.bitecoach.app.MainActivity]
 * in the :app module once all screens have been migrated to commonMain.
 * Until then, :app's MainActivity continues to serve Android users.
 */
class ComposeAppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BiteCoachApp()
        }
    }
}
