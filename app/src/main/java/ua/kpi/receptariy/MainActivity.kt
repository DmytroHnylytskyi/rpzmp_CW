package ua.kpi.receptariy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.receptariy.data.notifications.TimerNotificationHelper
import ua.kpi.receptariy.di.AppContainer
import ua.kpi.receptariy.navigation.Screen
import ua.kpi.receptariy.ui.components.VectorIcon
import ua.kpi.receptariy.ui.screens.CookbookScreen
import ua.kpi.receptariy.ui.screens.CookingModeScreen
import ua.kpi.receptariy.ui.screens.DiscoverScreen
import ua.kpi.receptariy.ui.screens.ProfileScreen
import ua.kpi.receptariy.ui.screens.RecipeDetailScreen
import ua.kpi.receptariy.ui.screens.RecipeEditorScreen
import ua.kpi.receptariy.ui.screens.SearchScreen
import ua.kpi.receptariy.ui.screens.ShoppingListScreen
import ua.kpi.receptariy.ui.screens.TimersScreen
import ua.kpi.receptariy.ui.theme.ReceptariyTheme
import ua.kpi.receptariy.ui.viewmodel.ReceptariyViewModel

/** Головна точка входу мобільного застосунку «Рецептарій». */
class MainActivity : ComponentActivity() {

    private val pendingRoute = mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent.getBooleanExtra(TimerNotificationHelper.EXTRA_OPEN_TIMERS, false)) {
            pendingRoute.value = Screen.Timers.route
        }

        setContent {
            ReceptariyTheme {
                val context = LocalContext.current
                val container = remember(context) { AppContainer.get(context) }
                val navController = rememberNavController()
                val viewModel: ReceptariyViewModel = viewModel(
                    factory = ReceptariyViewModel.factory(
                        repository = container.recipeRepository,
                        timerScheduler = container.timerScheduler,
                        syncCoordinator = container.syncCoordinator
                    )
                )
                val state by viewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                val pending by pendingRoute
                LaunchedEffect(pending) {
                    pending?.let { route ->
                        navController.navigate(route) { launchSingleTop = true }
                        pendingRoute.value = null
                    }
                }

                LaunchedEffect(state.statusMessage) {
                    val message = state.statusMessage
                    if (message != null) {
                        snackbarHostState.showSnackbar(message)
                        viewModel.clearStatusMessage()
                    }
                }

                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                val navItems = listOf(
                    BottomNavItem(Screen.Discover.route, "Головна", R.drawable.ic_home),
                    BottomNavItem(Screen.Search.route, "Пошук", R.drawable.ic_search),
                    BottomNavItem(Screen.Cookbook.route, "Книга", R.drawable.ic_book),
                    BottomNavItem(Screen.Timers.route, "Таймери", R.drawable.ic_timer),
                    BottomNavItem(Screen.Profile.route, "Профіль", R.drawable.ic_profile)
                )

                val topLevelRoutes = remember { navItems.map { it.route }.toSet() }
                val showBars = currentRoute == null || currentRoute in topLevelRoutes

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (showBars) {
                            TopAppBar(
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        VectorIcon(
                                            resId = R.drawable.ic_chef_hat,
                                            contentDescription = null,
                                            size = 22.dp,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Рецептарій",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { navController.navigate(Screen.ShoppingList.route) }
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (state.uncheckedShoppingCount > 0) {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                                    ) {
                                                        Text(state.uncheckedShoppingCount.toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            VectorIcon(
                                                resId = R.drawable.ic_shopping_bag,
                                                contentDescription = "Список покупок",
                                                size = 21.dp,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { navController.navigate(Screen.RecipeEditor.createRoute()) }
                                    ) {
                                        VectorIcon(
                                            resId = R.drawable.ic_plus,
                                            contentDescription = "Створити рецепт",
                                            size = 21.dp,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (showBars) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (item.route == Screen.Timers.route && state.activeTimersCount > 0) {
                                                        Badge(
                                                            containerColor = MaterialTheme.colorScheme.secondary,
                                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                                        ) {
                                                            Text(state.activeTimersCount.toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                VectorIcon(
                                                    resId = item.iconRes,
                                                    contentDescription = item.title,
                                                    size = 21.dp,
                                                    tint = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Discover.route
                        ) {
                            composable(Screen.Discover.route) {
                                DiscoverScreen(
                                    state = state,
                                    onSelectCategory = viewModel::selectDiscoverCategory,
                                    onOpenRecipe = { id -> navController.navigate(Screen.RecipeDetail.createRoute(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenSearch = {
                                        navController.navigate(Screen.Search.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenShopping = { navController.navigate(Screen.ShoppingList.route) },
                                    onOpenCreateRecipe = { navController.navigate(Screen.RecipeEditor.createRoute()) },
                                    onFetchRandomOnline = {
                                        viewModel.fetchRandomOnlineRecipe { id ->
                                            navController.navigate(Screen.RecipeDetail.createRoute(id))
                                        }
                                    }
                                )
                            }

                            composable(Screen.Search.route) {
                                SearchScreen(
                                    state = state,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onIngredientQueryChange = viewModel::updateIngredientQuery,
                                    onCategoryChange = viewModel::setFilterCategory,
                                    onCuisineChange = viewModel::setFilterCuisine,
                                    onDifficultyChange = viewModel::setFilterDifficulty,
                                    onDietChange = viewModel::setFilterDiet,
                                    onMaxTimeChange = viewModel::setMaxTimeMinutes,
                                    onOnlyVideoChange = viewModel::setOnlyWithVideo,
                                    onSortChange = viewModel::setSortOrder,
                                    onResetFilters = viewModel::resetFilters,
                                    onSearchOnline = viewModel::searchOnlineRecipes,
                                    onOpenRecipe = { id -> navController.navigate(Screen.RecipeDetail.createRoute(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(Screen.Cookbook.route) {
                                CookbookScreen(
                                    state = state,
                                    onOpenRecipe = { id -> navController.navigate(Screen.RecipeDetail.createRoute(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onCreateRecipe = { navController.navigate(Screen.RecipeEditor.createRoute()) },
                                    onOpenShoppingList = { navController.navigate(Screen.ShoppingList.route) }
                                )
                            }

                            composable(Screen.Timers.route) {
                                TimersScreen(
                                    timers = state.timers,
                                    onStartNewTimer = { label, sec -> viewModel.addAndStartTimer(label, sec) },
                                    onTogglePause = viewModel::toggleTimerPause,
                                    onResetTimer = viewModel::resetTimer,
                                    onAddMinute = viewModel::addMinuteToTimer,
                                    onRemoveTimer = viewModel::removeTimer
                                )
                            }

                            composable(Screen.Profile.route) {
                                ProfileScreen(
                                    state = state,
                                    onUpdatePreferences = viewModel::updatePreferences,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onCheckServerHealth = viewModel::checkServerHealth,
                                    onRegisterOnServer = viewModel::registerOnServer,
                                    onLoginOnServer = viewModel::loginOnServer,
                                    onSyncWithServer = viewModel::syncWithServer,
                                    onLogoutFromServer = viewModel::logoutFromServer,
                                    onOpenShoppingList = { navController.navigate(Screen.ShoppingList.route) }
                                )
                            }

                            composable(Screen.ShoppingList.route) {
                                ShoppingListScreen(
                                    items = state.shoppingList,
                                    onBack = { navController.popBackStack() },
                                    onAddManualItem = viewModel::addManualShoppingItem,
                                    onToggleItem = viewModel::toggleShoppingItem,
                                    onRemoveItem = viewModel::removeShoppingItem,
                                    onClearChecked = viewModel::clearCheckedShoppingItems
                                )
                            }

                            composable(
                                route = Screen.RecipeDetail.route,
                                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
                            ) { entry ->
                                val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                                val recipe = state.allRecipes.firstOrNull { it.id == recipeId }
                                RecipeDetailScreen(
                                    recipe = recipe,
                                    savedNote = state.recipeNotes[recipeId].orEmpty(),
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { viewModel.toggleFavorite(recipeId) },
                                    onStartCookingMode = { srv ->
                                        navController.navigate(Screen.CookingMode.createRoute(recipeId, srv))
                                    },
                                    onAddIngredientsToShopping = { list ->
                                        viewModel.addIngredientsToShopping(list, recipe?.title.orEmpty())
                                    },
                                    onStartStepTimer = { label, seconds ->
                                        viewModel.addAndStartTimer(label, seconds, recipeId)
                                    },
                                    onSaveNote = { text -> viewModel.saveRecipeNote(recipeId, text) },
                                    onEditRecipe = {
                                        navController.navigate(Screen.RecipeEditor.createRoute(recipeId))
                                    },
                                    onDeleteRecipe = {
                                        viewModel.deleteUserRecipe(recipeId)
                                    }
                                )
                            }

                            composable(
                                route = Screen.CookingMode.route,
                                arguments = listOf(
                                    navArgument("recipeId") { type = NavType.StringType },
                                    navArgument("servings") { type = NavType.IntType }
                                )
                            ) { entry ->
                                val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                                val servings = entry.arguments?.getInt("servings") ?: 2
                                val recipe = state.allRecipes.firstOrNull { it.id == recipeId }
                                CookingModeScreen(
                                    recipe = recipe,
                                    servings = servings,
                                    onBack = { navController.popBackStack() },
                                    onStartStepTimer = { label, seconds ->
                                        viewModel.addAndStartTimer(label, seconds, recipeId)
                                    },
                                    onOpenTimers = {
                                        navController.navigate(Screen.Timers.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }

                            composable(
                                route = Screen.RecipeEditor.route,
                                arguments = listOf(
                                    navArgument("recipeId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val recipeId = entry.arguments?.getString("recipeId")
                                val existing = recipeId?.let { id -> state.allRecipes.firstOrNull { it.id == id } }
                                RecipeEditorScreen(
                                    existingRecipe = existing,
                                    onBack = { navController.popBackStack() },
                                    onSave = viewModel::saveUserRecipe
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(TimerNotificationHelper.EXTRA_OPEN_TIMERS, false)) {
            pendingRoute.value = Screen.Timers.route
        }
    }
}

private data class BottomNavItem(
    val route: String,
    val title: String,
    @param:DrawableRes val iconRes: Int
)
