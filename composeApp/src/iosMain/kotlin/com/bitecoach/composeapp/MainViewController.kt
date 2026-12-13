package com.bitecoach.composeapp

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * iOS entry point for the :composeApp module.
 *
 * Called from Swift in [iosApp/iosApp/ContentView.swift]:
 *
 * ```swift
 * import composeApp
 *
 * struct ContentView: View {
 *     var body: some View {
 *         ComposeView()
 *             .ignoresSafeArea(.keyboard)
 *     }
 * }
 *
 * struct ComposeView: UIViewControllerRepresentable {
 *     func makeUIViewController(context: Context) -> UIViewController {
 *         MainViewControllerKt.MainViewController()
 *     }
 *     func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
 * }
 * ```
 */
fun MainViewController(): UIViewController =
    ComposeUIViewController { BiteCoachApp() }
