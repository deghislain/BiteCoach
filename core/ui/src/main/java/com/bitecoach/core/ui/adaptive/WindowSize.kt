package com.bitecoach.core.ui.adaptive

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

/**
 * Convenience enum that collapses the M3 [WindowSizeClass] into three
 * named buckets that map directly to UX decisions:
 *
 * | Bucket   | Width           | Typical device            |
 * |----------|-----------------|---------------------------|
 * | COMPACT  | < 600 dp        | Portrait phone            |
 * | MEDIUM   | 600 – 840 dp    | Large phone landscape, 7" tablet |
 * | EXPANDED | ≥ 840 dp        | 10"+ tablet, desktop      |
 */
enum class WindowSizeBucket { COMPACT, MEDIUM, EXPANDED }

fun WindowSizeClass.toBucket(): WindowSizeBucket = when (widthSizeClass) {
    WindowWidthSizeClass.Compact  -> WindowSizeBucket.COMPACT
    WindowWidthSizeClass.Medium   -> WindowSizeBucket.MEDIUM
    else                          -> WindowSizeBucket.EXPANDED
}

/** True when the device is likely a tablet or large-screen foldable. */
val WindowSizeClass.isTablet: Boolean
    get() = widthSizeClass != WindowWidthSizeClass.Compact

/** True when the app should show a persistent navigation rail/drawer. */
val WindowSizeClass.showPersistentNav: Boolean
    get() = widthSizeClass != WindowWidthSizeClass.Compact

/** True for the expanded two-pane layout. */
val WindowSizeClass.showNavigationDrawer: Boolean
    get() = widthSizeClass == WindowWidthSizeClass.Expanded
