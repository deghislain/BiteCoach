package com.bitecoach.app.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

/**
 * All navigation destinations in the app.
 *
 * Destinations that carry a [Long] argument (listId) declare typed
 * [navArguments] so Navigation Compose handles the conversion safely —
 * no manual [String.toLongOrNull] parsing that can silently produce null.
 */
sealed class Screen(val route: String) {

    /** Nav arguments for destinations that carry a [Long] argument. */
    open val navArguments: List<NamedNavArgument> = emptyList()

    // ── Auth ──────────────────────────────────────────────────────────────────
    data object Login    : Screen("login")
    data object Register : Screen("register")

    // ── Main ──────────────────────────────────────────────────────────────────
    data object Profile        : Screen("profile")
    data object GroceryLists   : Screen("grocery_lists")
    data object CreateList     : Screen("create_list")
    data object Settings       : Screen("settings")
    data object NutritionCoach : Screen("nutrition_coach")

    // ── List-scoped ───────────────────────────────────────────────────────────
    data object ListDetail : Screen("list_detail/{${ARG_LIST_ID}}") {
        override val navArguments = listOf(
            navArgument(ARG_LIST_ID) { type = NavType.LongType }
        )
        fun withId(id: Long) = "list_detail/$id"
    }

    data object AddProduct : Screen("add_product/{${ARG_LIST_ID}}") {
        override val navArguments = listOf(
            navArgument(ARG_LIST_ID) { type = NavType.LongType }
        )
        fun withId(id: Long) = "add_product/$id"
    }

    data object EditProduct : Screen("edit_product/{${ARG_LIST_ID}}/{${ARG_PRODUCT_ID}}") {
        override val navArguments = listOf(
            navArgument(ARG_LIST_ID)    { type = NavType.LongType },
            navArgument(ARG_PRODUCT_ID) { type = NavType.LongType },
        )
        fun withIds(listId: Long, productId: Long) = "edit_product/$listId/$productId"
    }

    data object Recommendations : Screen("recommendations/{${ARG_LIST_ID}}") {
        override val navArguments = listOf(
            navArgument(ARG_LIST_ID) { type = NavType.LongType }
        )
        fun withId(id: Long) = "recommendations/$id"
    }

    companion object {
        const val ARG_LIST_ID    = "listId"
        const val ARG_PRODUCT_ID = "productId"
    }
}
