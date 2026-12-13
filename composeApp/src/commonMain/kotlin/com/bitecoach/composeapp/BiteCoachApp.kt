package com.bitecoach.composeapp

import androidx.compose.runtime.Composable

/**
 * Root composable shared between Android and iOS.
 *
 * During Phase M5, existing screens from :app are moved here one-by-one.
 * This placeholder renders a simple greeting to verify the KMP pipeline works
 * end-to-end before any screen migration begins.
 */
@Composable
fun BiteCoachApp() {
    // TODO (Phase M5): Replace with the real NavHost + BiteCoachNavGraph
    androidx.compose.material3.Text("BiteCoach — KMP bootstrap ✓")
}
