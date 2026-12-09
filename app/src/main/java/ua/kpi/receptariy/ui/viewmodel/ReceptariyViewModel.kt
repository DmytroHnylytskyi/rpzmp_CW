package ua.kpi.receptariy.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.kpi.receptariy.data.InMemoryRecipeRepository
import ua.kpi.receptariy.data.RecipeRepository
import ua.kpi.receptariy.data.SeedRecipeCatalog
import ua.kpi.receptariy.data.domain.RecipeFilterEngine
import ua.kpi.receptariy.data.model.CookingTimer
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.RecipeFilterState
import ua.kpi.receptariy.data.model.RecipeSortOrder
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.TimerStatus
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile
import java.util.UUID

/** Агрегований незмінний стан інтерфейсу застосунку. */
data class ReceptariyUiState(
    val allRecipes: List<Recipe> = emptyList(),
    val filteredRecipes: List<Recipe> = emptyList(),
    val favoriteRecipes: List<Recipe> = emptyList(),
    val userRecipes: List<Recipe> = emptyList(),
    val quickRecipes: List<Recipe> = emptyList(),
    val availableCuisines: List<String> = emptyList(),
    val selectedDiscoverCategory: RecipeCategory? = null,
    val filter: RecipeFilterState = RecipeFilterState(),
    val shoppingList: List<ShoppingItem> = emptyList(),
    val timers: List<CookingTimer> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val profile: UserProfile = UserProfile(),
    val statusMessage: String? = null
) {
    val activeTimersCount: Int
        get() = timers.count { it.status == TimerStatus.RUNNING }

    val uncheckedShoppingCount: Int
        get() = shoppingList.count { !it.isChecked }
}

/** Модель подання для керування каталогом рецептів, фільтрами, таймерами та профілем. */
class ReceptariyViewModel(
    private val repository: RecipeRepository = InMemoryRecipeRepository()
) : ViewModel() {

    private val discoverCategoryFlow = MutableStateFlow<RecipeCategory?>(null)
    private val filterFlow = MutableStateFlow(RecipeFilterState())
    private val timersFlow = MutableStateFlow(defaultTimers())
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        repository.observeRecipes(),
        repository.observeShoppingList(),
        repository.observePreferences(),
        repository.observeProfile()
    ) { recipes, shopping, preferences, profile ->
        BaseSnapshot(recipes, shopping, preferences, profile)
    }

    private val uiControlsFlow = combine(
        discoverCategoryFlow,
        filterFlow,
        timersFlow,
        statusMessageFlow
    ) { category, filter, timers, message ->
        ControlsSnapshot(category, filter, timers, message)
    }

    val uiState: StateFlow<ReceptariyUiState> = combine(
        baseDataFlow,
        uiControlsFlow
    ) { base, controls ->
        val filtered = RecipeFilterEngine.apply(base.recipes, controls.filter, base.preferences)
        ReceptariyUiState(
            allRecipes = base.recipes,
            filteredRecipes = filtered,
            favoriteRecipes = base.recipes.filter { it.isFavorite },
            userRecipes = base.recipes.filter { it.isUserCreated },
            quickRecipes = base.recipes.filter { it.totalTimeMinutes <= 30 },
            availableCuisines = SeedRecipeCatalog.availableCuisines(base.recipes),
            selectedDiscoverCategory = controls.discoverCategory,
            filter = controls.filter,
            shoppingList = base.shopping,
            timers = controls.timers,
            preferences = base.preferences,
            profile = base.profile,
            statusMessage = controls.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReceptariyUiState()
    )

    init {
        startTimerTicker()
    }

    fun selectDiscoverCategory(category: RecipeCategory?) {
        discoverCategoryFlow.value = category
    }

    fun updateSearchQuery(query: String) {
        filterFlow.update { it.copy(query = query) }
    }

    fun updateIngredientQuery(ingredientQuery: String) {
        filterFlow.update { it.copy(ingredientQuery = ingredientQuery) }
    }

    fun setFilterCategory(category: RecipeCategory?) {
        filterFlow.update { it.copy(category = category) }
    }

    fun setFilterCuisine(cuisine: String?) {
        filterFlow.update { it.copy(cuisine = cuisine) }
    }

    fun setFilterDifficulty(difficulty: DifficultyLevel?) {
        filterFlow.update { it.copy(difficulty = difficulty) }
    }

    fun setFilterDiet(diet: DietaryTag?) {
        filterFlow.update { it.copy(dietaryTag = diet) }
    }

    fun setMaxTimeMinutes(minutes: Int?) {
        filterFlow.update { it.copy(maxTimeMinutes = minutes) }
    }

    fun setOnlyWithVideo(onlyVideo: Boolean) {
        filterFlow.update { it.copy(onlyWithVideo = onlyVideo) }
    }

    fun setSortOrder(sortOrder: RecipeSortOrder) {
        filterFlow.update { it.copy(sortOrder = sortOrder) }
    }

    fun resetFilters() {
        filterFlow.value = RecipeFilterState()
    }

    fun findRecipeById(recipeId: String): Recipe? =
        uiState.value.allRecipes.firstOrNull { it.id == recipeId }

    fun toggleFavorite(recipeId: String) {
        repository.toggleFavorite(recipeId)
    }

    fun saveUserRecipe(recipe: Recipe) {
        repository.upsertRecipe(recipe)
        statusMessageFlow.value = "Рецепт «${recipe.title}» збережено"
    }

    fun deleteUserRecipe(recipeId: String) {
        repository.deleteRecipe(recipeId)
        statusMessageFlow.value = "Рецепт видалено з колекції"
    }

    fun addIngredientsToShopping(ingredients: List<Ingredient>, recipeTitle: String) {
        val items = ingredients.map { ing ->
            ShoppingItem(
                id = "shop-${UUID.randomUUID()}",
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                group = ing.group,
                recipeTitle = recipeTitle
            )
        }
        repository.addShoppingItems(items)
        statusMessageFlow.value = "Додано позицій до списку покупок: ${items.size}"
    }

    fun addManualShoppingItem(name: String, amount: Double, unit: String) {
        val item = ShoppingItem(
            id = "shop-${UUID.randomUUID()}",
            name = name.trim(),
            amount = amount,
            unit = unit.trim().ifBlank { "шт" }
        )
        repository.addShoppingItems(listOf(item))
    }

    fun toggleShoppingItem(itemId: String) {
        repository.toggleShoppingItem(itemId)
    }

    fun removeShoppingItem(itemId: String) {
        repository.removeShoppingItem(itemId)
    }

    fun clearCheckedShoppingItems() {
        repository.clearCheckedShoppingItems()
    }

    fun addAndStartTimer(label: String, durationSeconds: Int, recipeId: String? = null) {
        val safeSeconds = durationSeconds.coerceAtLeast(1)
        val timer = CookingTimer(
            id = "timer-${UUID.randomUUID()}",
            label = label.trim(),
            recipeId = recipeId,
            totalSeconds = safeSeconds,
            remainingSeconds = safeSeconds,
            status = TimerStatus.RUNNING
        )
        timersFlow.update { listOf(timer) + it }
        statusMessageFlow.value = "Таймер «${timer.label}» запущено"
    }

    fun toggleTimerPause(timerId: String) {
        timersFlow.update { list ->
            list.map { timer ->
                if (timer.id != timerId) {
                    timer
                } else {
                    when (timer.status) {
                        TimerStatus.RUNNING -> timer.copy(status = TimerStatus.PAUSED)
                        TimerStatus.READY, TimerStatus.PAUSED -> timer.copy(status = TimerStatus.RUNNING)
                        TimerStatus.FINISHED -> timer.copy(
                            remainingSeconds = timer.totalSeconds,
                            status = TimerStatus.RUNNING
                        )
                    }
                }
            }
        }
    }

    fun resetTimer(timerId: String) {
        timersFlow.update { list ->
            list.map { timer ->
                if (timer.id == timerId) {
                    timer.copy(remainingSeconds = timer.totalSeconds, status = TimerStatus.READY)
                } else {
                    timer
                }
            }
        }
    }

    fun addMinuteToTimer(timerId: String) {
        timersFlow.update { list ->
            list.map { timer ->
                if (timer.id == timerId) {
                    val newRemaining = timer.remainingSeconds + 60
                    val newTotal = maxOf(timer.totalSeconds, newRemaining)
                    val newStatus = if (timer.status == TimerStatus.FINISHED) TimerStatus.PAUSED else timer.status
                    timer.copy(
                        totalSeconds = newTotal,
                        remainingSeconds = newRemaining,
                        status = newStatus
                    )
                } else {
                    timer
                }
            }
        }
    }

    fun removeTimer(timerId: String) {
        timersFlow.update { list -> list.filterNot { it.id == timerId } }
    }

    fun updatePreferences(preferences: UserPreferences) {
        repository.updatePreferences(preferences)
    }

    fun updateProfile(profile: UserProfile) {
        repository.updateProfile(profile)
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                timersFlow.update { list ->
                    if (list.none { it.status == TimerStatus.RUNNING }) {
                        list
                    } else {
                        list.map { timer ->
                            if (timer.status != TimerStatus.RUNNING) {
                                timer
                            } else {
                                val next = (timer.remainingSeconds - 1).coerceAtLeast(0)
                                if (next == 0) {
                                    timer.copy(remainingSeconds = 0, status = TimerStatus.FINISHED)
                                } else {
                                    timer.copy(remainingSeconds = next)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private data class BaseSnapshot(
        val recipes: List<Recipe>,
        val shopping: List<ShoppingItem>,
        val preferences: UserPreferences,
        val profile: UserProfile
    )

    private data class ControlsSnapshot(
        val discoverCategory: RecipeCategory?,
        val filter: RecipeFilterState,
        val timers: List<CookingTimer>,
        val statusMessage: String?
    )

    companion object {
        private fun defaultTimers(): List<CookingTimer> = listOf(
            CookingTimer(
                id = "preset-pasta",
                label = "Паста аль денте",
                totalSeconds = 9 * 60,
                remainingSeconds = 9 * 60,
                status = TimerStatus.READY
            ),
            CookingTimer(
                id = "preset-egg",
                label = "Яйце пашот",
                totalSeconds = 4 * 60,
                remainingSeconds = 4 * 60,
                status = TimerStatus.READY
            )
        )
    }
}
