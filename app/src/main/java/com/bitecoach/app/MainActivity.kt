package com.bitecoach.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.bitecoach.app.navigation.BiteCoachNavGraph
import com.bitecoach.core.ui.theme.BiteCoachTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Recalculated on every configuration change (rotation, fold state, etc.)
            val windowSizeClass = calculateWindowSizeClass(this)
            BiteCoachTheme {
                BiteCoachNavGraph(windowSizeClass = windowSizeClass)
            }
        }
    }
}
