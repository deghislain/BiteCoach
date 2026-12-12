package com.bitecoach.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bitecoach.app.ui.auth.LoginScreen
import com.bitecoach.app.ui.auth.RegisterScreen
import com.bitecoach.app.ui.coach.NutritionCoachScreen
import com.bitecoach.app.ui.grocery.CreateListScreen
import com.bitecoach.app.ui.grocery.GroceryListsScreen
import com.bitecoach.app.ui.grocery.ListDetailScreen
import com.bitecoach.app.ui.product.AddProductScreen
import com.bitecoach.app.ui.product.EditProductScreen
import com.bitecoach.app.ui.profile.ProfileScreen
import com.bitecoach.app.ui.recommendations.RecommendationsScreen
import com.bitecoach.app.ui.settings.SettingsScreen
import com.bitecoach.core.ui.adaptive.NavDestination

// ── Top-level destinations shown in the persistent navigation component ───────

private val topLevelRoutes = listOf(
    NavDestination(
        route = Screen.GroceryLists.route,
        icon  = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
        label = "Lists",
    ),
    NavDestination(
        route = Screen.NutritionCoach.route,
        icon  = { Icon(Icons.Default.SmartToy, contentDescription = null) },
        label = "Coach",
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

private val authRoutes = setOf(Screen.Login.route, Screen.Register.route)

// Routes that show persistent navigation chrome (bottom bar / rail / drawer)
// NutritionCoach, Profile, Settings are all top-level destinations.

// ── Root composable ───────────────────────────────────────────────────────────

/**
 * Root composable. The [NavHost] is **always** instantiated exactly once so
 * Compose never discards and re-creates it. The adaptive navigation chrome
 * (bottom bar / rail / drawer) is layered *around* the NavHost content via
 * a single [Scaffold] / [Row] / [PermanentNavigationDrawer] that reacts to
 * [WindowSizeClass] and the current route — purely via visibility, not by
 * wrapping NavHost itself.
 */
@Composable
fun BiteCoachNavGraph(
    windowSizeClass: WindowSizeClass,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Show nav chrome only when outside auth screens
    val showNav = currentRoute != null && currentRoute !in authRoutes

    fun onTopLevelNavigate(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState    = true
        }
    }

    // The NavHost content — extracted so the same instance is embedded in
    // whichever chrome wrapper is active. Never placed inside an if/else.
    val navHostContent: @Composable (Modifier) -> Unit = { modifier ->
        NavHost(
            navController      = navController,
            startDestination   = startDestination,
            modifier           = modifier,
        ) {
            // ── Auth ──────────────────────────────────────────────────────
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

            // ── Main ──────────────────────────────────────────────────────
            composable(Screen.Profile.route) {
                ProfileScreen(onSaved = { navController.navigate(Screen.GroceryLists.route) })
            }
            composable(Screen.GroceryLists.route) {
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
                route     = Screen.ListDetail.route,
                arguments = Screen.ListDetail.navArguments,
            ) { backStack ->
                val listId = backStack.arguments?.getLong(Screen.ARG_LIST_ID) ?: return@composable
                ListDetailScreen(
                    listId        = listId,
                    onAddProduct  = { navController.navigate(Screen.AddProduct.withId(listId)) },
                    onEditProduct = { productId ->
                        navController.navigate(Screen.EditProduct.withIds(listId, productId))
                    },
                    onRecommend   = { navController.navigate(Screen.Recommendations.withId(listId)) },
                    onBack        = { navController.popBackStack() },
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
                route     = Screen.EditProduct.route,
                arguments = Screen.EditProduct.navArguments,
            ) { backStack ->
                val listId    = backStack.arguments?.getLong(Screen.ARG_LIST_ID)    ?: return@composable
                val productId = backStack.arguments?.getLong(Screen.ARG_PRODUCT_ID) ?: return@composable
                EditProductScreen(
                    productId = productId,
                    listId    = listId,
                    onDone    = { navController.popBackStack() },
                    onBack    = { navController.popBackStack() },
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
            composable(Screen.NutritionCoach.route) {
                NutritionCoachScreen(onBack = { navController.popBackStack() })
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

    // ── Adaptive shell — wraps navHostContent without re-creating NavHost ─────

    when {
        // Tablet expanded — permanent drawer
        showNav && windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet {
                        topLevelRoutes.forEach { dest ->
                            NavigationDrawerItem(
                                label    = { Text(dest.label) },
                                selected = currentRoute == dest.route,
                                onClick  = { onTopLevelNavigate(dest.route) },
                                icon     = dest.icon,
                            )
                        }
                    }
                },
            ) { navHostContent(Modifier.fillMaxSize()) }
        }

        // Large phone / small tablet — navigation rail
        showNav && windowSizeClass.widthSizeClass == WindowWidthSizeClass.Medium -> {
            Row(Modifier.fillMaxSize()) {
                NavigationRail {
                    topLevelRoutes.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route,
                            onClick  = { onTopLevelNavigate(dest.route) },
                            icon     = dest.icon,
                            label    = { Text(dest.label) },
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    navHostContent(Modifier.fillMaxSize())
                }
            }
        }

        // Phone compact with nav bar — or auth screens (showNav = false, no bottom bar)
        else -> {
            Scaffold(
                bottomBar = {
                    if (showNav) {
                        NavigationBar {
                            topLevelRoutes.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentRoute == dest.route,
                                    onClick  = { onTopLevelNavigate(dest.route) },
                                    icon     = dest.icon,
                                    label    = { Text(dest.label) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                navHostContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }
    }
}
