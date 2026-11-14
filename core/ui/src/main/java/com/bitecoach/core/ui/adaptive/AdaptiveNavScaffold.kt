package com.bitecoach.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A single navigation destination that can appear in a BottomBar, Rail, or Drawer.
 *
 * @param route     Navigation route this item represents.
 * @param icon      Lambda returning the icon composable.
 * @param label     Human-readable label shown in rails and drawers.
 */
data class NavDestination(
    val route: String,
    val icon: @Composable () -> Unit,
    val label: String,
)

/**
 * Adaptive scaffold that switches between:
 *
 * - **Compact** (phone portrait): [bottomBar] is shown — standard phone layout.
 * - **Medium** (large phone landscape / 7" tablet): [NavigationRail] on the leading edge.
 * - **Expanded** (10"+ tablet): [PermanentNavigationDrawer] with a wide persistent drawer.
 *
 * The [content] lambda receives the currently-selected route so individual
 * screens can adapt their own internal layout (e.g. show a detail pane).
 *
 * @param windowSizeClass   Current window size from [calculateWindowSizeClass].
 * @param destinations      Top-level destinations to show in the nav component.
 * @param currentRoute      Currently active route — drives selected state highlighting.
 * @param onNavigate        Called with the destination route when the user taps a nav item.
 * @param bottomBar         The compact bottom navigation composable (shown on phones only).
 * @param content           Main screen content.
 */
@Composable
fun AdaptiveNavScaffold(
    windowSizeClass: WindowSizeClass,
    destinations: List<NavDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    when (windowSizeClass.toBucket()) {
        WindowSizeBucket.COMPACT -> {
            // Phone — standard Scaffold with BottomBar
            Scaffold(bottomBar = bottomBar) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) { content() }
            }
        }
        WindowSizeBucket.MEDIUM -> {
            // Large phone landscape / small tablet — NavigationRail
            Row(Modifier.fillMaxSize()) {
                NavigationRail {
                    destinations.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route,
                            onClick  = { onNavigate(dest.route) },
                            icon     = dest.icon,
                            label    = { Text(dest.label) },
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            }
        }
        WindowSizeBucket.EXPANDED -> {
            // Tablet / desktop — Permanent (always visible) navigation drawer
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(Modifier.padding(end = 8.dp)) {
                        destinations.forEach { dest ->
                            NavigationDrawerItem(
                                label    = { Text(dest.label) },
                                selected = currentRoute == dest.route,
                                onClick  = { onNavigate(dest.route) },
                                icon     = dest.icon,
                            )
                        }
                    }
                },
            ) {
                content()
            }
        }
    }
}

/**
 * A simple two-pane layout for expanded screens (tablets).
 *
 * On compact/medium screens [detailContent] is omitted and the caller
 * uses navigation to push a detail screen instead.
 *
 * @param windowSizeClass  Current window size.
 * @param listWeight       Fraction of horizontal space given to the list pane (default 0.4).
 * @param listContent      The list / master pane.
 * @param detailContent    The detail pane — only rendered on expanded screens.
 */
@Composable
fun TwoPaneLayout(
    windowSizeClass: WindowSizeClass,
    listWeight: Float = 0.4f,
    listContent: @Composable () -> Unit,
    detailContent: @Composable () -> Unit,
) {
    if (windowSizeClass.showNavigationDrawer) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(listWeight).fillMaxHeight()) { listContent() }
            Box(Modifier.weight(1f - listWeight).fillMaxHeight()) { detailContent() }
        }
    } else {
        // Single-pane — the caller decides which pane to show via navigation
        listContent()
    }
}
