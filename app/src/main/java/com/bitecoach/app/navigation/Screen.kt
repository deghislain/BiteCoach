package com.bitecoach.app.navigation

/**
 * All navigation destinations in the app.
 * Using sealed class so the NavGraph and NavBar share one source of truth.
 */
sealed class Screen(val route: String) {
    // Auth
    data object Login        : Screen("login")
    data object Register     : Screen("register")

    // Main
    data object Profile      : Screen("profile")
    data object GroceryLists : Screen("grocery_lists")
    data object CreateList   : Screen("create_list")
    data object ListDetail   : Screen("list_detail/{listId}") {
        fun withId(id: Long) = "list_detail/$id"
    }
    data object AddProduct   : Screen("add_product/{listId}") {
        fun withId(id: Long) = "add_product/$id"
    }
    data object Recommendations : Screen("recommendations/{listId}") {
        fun withId(id: Long) = "recommendations/$id"
    }
    data object Settings     : Screen("settings")
}
