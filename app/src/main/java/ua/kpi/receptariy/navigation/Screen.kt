package ua.kpi.receptariy.navigation

/** Типізовані маршрути навігаційного графа застосунку. */
sealed class Screen(val route: String) {

    data object Discover : Screen("discover")
    data object Search : Screen("search")
    data object Cookbook : Screen("cookbook")
    data object Timers : Screen("timers")
    data object Profile : Screen("profile")
    data object ShoppingList : Screen("shopping_list")

    data object RecipeDetail : Screen("recipe_detail/{recipeId}") {
        fun createRoute(recipeId: String): String = "recipe_detail/$recipeId"
    }

    data object CookingMode : Screen("cooking_mode/{recipeId}/{servings}") {
        fun createRoute(recipeId: String, servings: Int): String = "cooking_mode/$recipeId/$servings"
    }

    data object RecipeEditor : Screen("recipe_editor?recipeId={recipeId}") {
        fun createRoute(recipeId: String? = null): String =
            if (recipeId.isNullOrBlank()) "recipe_editor" else "recipe_editor?recipeId=$recipeId"
    }
}
