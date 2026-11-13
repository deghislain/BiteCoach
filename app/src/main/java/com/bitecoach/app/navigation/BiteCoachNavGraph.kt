package com.bitecoach.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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

@Composable
fun BiteCoachNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route,
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // ── Auth ──────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess  = { navController.navigate(Screen.GroceryLists.route) { popUpTo(Screen.Login.route) { inclusive = true } } },
                onNavigateToReg = { navController.navigate(Screen.Register.route) },
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered    = { navController.navigate(Screen.Profile.route) { popUpTo(Screen.Register.route) { inclusive = true } } },
                onNavigateToLogin = { navController.popBackStack() },
            )
        }

        // ── Main ──────────────────────────────────────────────────────────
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
        composable(Screen.ListDetail.route) { backStack ->
            val listId = backStack.arguments?.getString("listId")?.toLongOrNull() ?: return@composable
            ListDetailScreen(
                listId       = listId,
                onAddProduct = { navController.navigate(Screen.AddProduct.withId(listId)) },
                onRecommend  = { navController.navigate(Screen.Recommendations.withId(listId)) },
                onBack       = { navController.popBackStack() },
            )
        }
        composable(Screen.AddProduct.route) { backStack ->
            val listId = backStack.arguments?.getString("listId")?.toLongOrNull() ?: return@composable
            AddProductScreen(
                listId = listId,
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Recommendations.route) { backStack ->
            val listId = backStack.arguments?.getString("listId")?.toLongOrNull() ?: return@composable
            RecommendationsScreen(
                listId = listId,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
