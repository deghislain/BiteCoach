package com.bitecoach.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bitecoach.app.ui.auth.LoginScreen
import com.bitecoach.app.ui.auth.RegisterScreen
import com.bitecoach.app.ui.grocery.CreateListScreen
import com.bitecoach.app.ui.grocery.GroceryListsScreen
import com.bitecoach.app.ui.grocery.ListDetailScreen
import com.bitecoach.app.ui.product.AddProductScreen
import com.bitecoach.app.ui.profile.ProfileScreen
import com.bitecoach.app.ui.recommendations.RecommendationsScreen
import com.bitecoach.app.ui.settings.SettingsScreen
import com.bitecoach.core.ui.adaptive.AdaptiveNavScaffold
import com.bitecoach.core.ui.adaptive.NavDestination

// ── Top-level destinations shown in the persistent navigation component ───────

private val topLevelDestinations = listOf(
    NavDestination(
        route = Screen.GroceryLists.route,
        icon  = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
        label = "Lists",
    ),
    NavDestination(
        route = Screen.Profile.route,
        icon  = { Icon(Icons.Default.Person, contentDescription = null) },
        label = "Profile",
    ),
    NavDestination(
        route = Screen.Settings.route,
        icon  = { Icon(Icons.Default.Settings, contentDescription = null) },
        label = "Settings",
    ),
)

// ── Root composable ───────────────────────────────────────────────────────────

/**
 * Root composable wiring navigation to an adaptive shell.
 *
 * - **Phone (compact)**: bottom navigation bar.
 * - **Large phone / small tablet (medium)**: navigation rail on the leading edge.
 * - **Tablet (expanded)**: permanent navigation drawer.
 *
 * The nav bar / rail / drawer is only shown while the user is in the main
 * authenticated section (not on auth or on-boarding screens).
 *
 * @param windowSizeClass  Provided by [MainActivity] via [calculateWindowSizeClass].
 * @param navController    Injected in tests; defaults to a remembered controller.
 * @param startDestination Injected in tests; defaults to [Screen.Login].
 */
@Composable
fun BiteCoachNavGraph(
    windowSizeClass: WindowSizeClass,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Show the persistent navigation component only on main (post-auth) screens
    val isMainScreen = currentRoute in topLevelDestinations.map { it.route }

    if (isMainScreen) {
        AdaptiveNavScaffold(
            windowSizeClass = windowSizeClass,
            destinations    = topLevelDestinations,
            currentRoute    = currentRoute,
            onNavigate      = { route ->
                navController.navigate(route) {
                    // Pop up to the graph root to avoid stacking destinations
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState    = true
                }
            },
            bottomBar = {
                BiteCoachBottomBar(
                    destinations = topLevelDestinations,
                    currentRoute = currentRoute,
                    onNavigate   = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    },
                )
            },
        ) {
            AppNavHost(navController = navController, startDestination = startDestination)
        }
    } else {
        // Auth / on-boarding — full-screen, no nav chrome
        AppNavHost(navController = navController, startDestination = startDestination)
    }
}

// ── Bottom navigation bar (compact screens) ───────────────────────────────────

@Composable
private fun BiteCoachBottomBar(
    destinations: List<NavDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    NavigationBar {
        destinations.forEach { dest ->
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick  = { onNavigate(dest.route) },
                icon     = dest.icon,
                label    = { Text(dest.label) },
            )
        }
    }
}

// ── NavHost with all destinations ─────────────────────────────────────────────

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // ── Auth ──────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess  = {
                    navController.navigate(Screen.GroceryLists.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToReg = { navController.navigate(Screen.Register.route) },
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered      = {
                    navController.navigate(Screen.Profile.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popBackStack() },
            )
        }

        // ── Main ──────────────────────────────────────────────────────────
        composable(Screen.Profile.route) {
            ProfileScreen(onSaved = { navController.navigate(Screen.GroceryLists.route) })
        }
        composable(Screen.GroceryLists.route) {
            // On phone the top-bar actions navigate imperatively;
            // on tablet the nav rail/drawer handles Profile & Settings already.
            GroceryListsScreen(
                onCreateList = { navController.navigate(Screen.CreateList.route) },
                onOpenList   = { id -> navController.navigate(Screen.ListDetail.withId(id)) },
                onProfile    = { navController.navigate(Screen.Profile.route) },
                onSettings   = { navController.navigate(Screen.Settings.route) },
            )
        }
        composable(Screen.CreateList.route) {
            CreateListScreen(
                onCreated = { id ->
                    navController.navigate(Screen.ListDetail.withId(id)) {
                        popUpTo(Screen.CreateList.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route    = Screen.ListDetail.route,
            arguments = Screen.ListDetail.navArguments,
        ) { backStack ->
            val listId = backStack.arguments?.getLong(Screen.ARG_LIST_ID) ?: return@composable
            ListDetailScreen(
                listId       = listId,
                onAddProduct = { navController.navigate(Screen.AddProduct.withId(listId)) },
                onRecommend  = { navController.navigate(Screen.Recommendations.withId(listId)) },
                onBack       = { navController.popBackStack() },
            )
        }
        composable(
            route     = Screen.AddProduct.route,
            arguments = Screen.AddProduct.navArguments,
        ) { backStack ->
            val listId = backStack.arguments?.getLong(Screen.ARG_LIST_ID) ?: return@composable
            AddProductScreen(
                listId = listId,
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route     = Screen.Recommendations.route,
            arguments = Screen.Recommendations.navArguments,
        ) { backStack ->
            val listId = backStack.arguments?.getLong(Screen.ARG_LIST_ID) ?: return@composable
            RecommendationsScreen(
                listId = listId,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack   = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
    }
}
