package ua.kpi.receptariy.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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
import ua.kpi.receptariy.data.notifications.NoOpTimerScheduler
import ua.kpi.receptariy.data.notifications.TimerNotificationScheduler
import ua.kpi.receptariy.data.remote.NoOpServerSyncCoordinator
import ua.kpi.receptariy.data.remote.ServerSyncCoordinator
import java.util.UUID

/** Пара рецепта та збереженої особистої нотатки користувача. */
data class RecipeNoteItem(
    val recipe: Recipe,
    val noteText: String
)

/** Агрегований незмінний стан інтерфейсу застосунку. */
data class ReceptariyUiState(
    val allRecipes: List<Recipe> = emptyList(),
    val filteredRecipes: List<Recipe> = emptyList(),
    val favoriteRecipes: List<Recipe> = emptyList(),
    val userRecipes: List<Recipe> = emptyList(),
    val notedRecipes: List<RecipeNoteItem> = emptyList(),
    val quickRecipes: List<Recipe> = emptyList(),
    val availableCuisines: List<String> = emptyList(),
    val recipeNotes: Map<String, String> = emptyMap(),
    val selectedDiscoverCategory: RecipeCategory? = null,
    val filter: RecipeFilterState = RecipeFilterState(),
    val shoppingList: List<ShoppingItem> = emptyList(),
    val timers: List<CookingTimer> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val profile: UserProfile = UserProfile(),
    val isRemoteLoading: Boolean = false,
    val lastSyncSummary: String? = null,
    val statusMessage: String? = null
) {
    val activeTimersCount: Int
        get() = timers.count { it.status == TimerStatus.RUNNING }

    val uncheckedShoppingCount: Int
        get() = shoppingList.count { !it.isChecked }
}

/** Модель подання для керування каталогом рецептів, зовнішнім API, синхронізацією та профілем. */
class ReceptariyViewModel(
    private val repository: RecipeRepository = InMemoryRecipeRepository(),
    private val timerScheduler: TimerNotificationScheduler = NoOpTimerScheduler,
    private val syncCoordinator: ServerSyncCoordinator = NoOpServerSyncCoordinator
) : ViewModel() {

    private val discoverCategoryFlow = MutableStateFlow<RecipeCategory?>(null)
    private val filterFlow = MutableStateFlow(RecipeFilterState())
    private val timersFlow = MutableStateFlow(defaultTimers())
    private val loadingFlow = MutableStateFlow(false)
    private val lastSyncSummaryFlow = MutableStateFlow<String?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        repository.observeRecipes(),
        repository.observeShoppingList(),
        repository.observePreferences(),
        repository.observeProfile(),
        repository.observeRecipeNotes()
    ) { recipes, shopping, preferences, profile, notes ->
        BaseSnapshot(recipes, shopping, preferences, profile, notes)
    }

    private val uiControlsFlow = combine(
        discoverCategoryFlow,
        filterFlow,
        timersFlow,
        loadingFlow,
        statusMessageFlow
    ) { category, filter, timers, loading, message ->
        ControlsSnapshot(category, filter, timers, loading, message)
    }

    val uiState: StateFlow<ReceptariyUiState> = combine(
        baseDataFlow,
        uiControlsFlow,
        lastSyncSummaryFlow
    ) { base, controls, syncSummary ->
        val filtered = RecipeFilterEngine.apply(base.recipes, controls.filter, base.preferences)
        val noted = base.recipes.mapNotNull { recipe ->
            val note = base.notes[recipe.id]?.trim().orEmpty()
            if (note.isNotEmpty()) RecipeNoteItem(recipe, note) else null
        }
        ReceptariyUiState(
            allRecipes = base.recipes,
            filteredRecipes = filtered,
            favoriteRecipes = base.recipes.filter { it.isFavorite },
            userRecipes = base.recipes.filter { it.isUserCreated },
            notedRecipes = noted,
            quickRecipes = base.recipes.filter { it.totalTimeMinutes <= 30 },
            availableCuisines = SeedRecipeCatalog.availableCuisines(base.recipes),
            recipeNotes = base.notes,
            selectedDiscoverCategory = controls.discoverCategory,
            filter = controls.filter,
            shoppingList = base.shopping,
            timers = controls.timers,
            preferences = base.preferences,
            profile = base.profile,
            isRemoteLoading = controls.isLoading,
            lastSyncSummary = syncSummary,
            statusMessage = controls.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReceptariyUiState()
    )

    init {
        viewModelScope.launch { repository.ensureInitialized() }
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

    fun searchOnlineRecipes(query: String) {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = repository.searchOnlineAndCache(query)
            loadingFlow.value = false
            result.fold(
                onSuccess = { count ->
                    statusMessageFlow.value = if (count > 0) {
                        "Завантажено та збережено рецептів з TheMealDB: $count"
                    } else {
                        "У зовнішньому каталозі TheMealDB страв за запитом не знайдено"
                    }
                },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Помилка звернення до TheMealDB API"
                }
            )
        }
    }

    fun fetchRandomOnlineRecipe(onLoaded: (String) -> Unit) {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = repository.fetchRandomOnlineRecipe()
            loadingFlow.value = false
            result.fold(
                onSuccess = { recipe ->
                    statusMessageFlow.value = "Отримано рецепт із TheMealDB: «${recipe.title}»"
                    onLoaded(recipe.id)
                },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Не вдалося завантажити випадковий рецепт"
                }
            )
        }
    }

    fun toggleFavorite(recipeId: String) {
        viewModelScope.launch { repository.toggleFavorite(recipeId) }
    }

    fun saveUserRecipe(recipe: Recipe) {
        viewModelScope.launch {
            repository.upsertRecipe(recipe)
            statusMessageFlow.value = "Рецепт «${recipe.title}» збережено в локальній БД"
        }
    }

    fun deleteUserRecipe(recipeId: String) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            statusMessageFlow.value = "Рецепт видалено з локальної БД"
        }
    }

    fun saveRecipeNote(recipeId: String, noteText: String) {
        viewModelScope.launch {
            repository.saveRecipeNote(recipeId, noteText)
            statusMessageFlow.value = "Особисту нотатку збережено"
        }
    }

    fun addIngredientsToShopping(ingredients: List<Ingredient>, recipeTitle: String) {
        viewModelScope.launch {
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
    }

    fun addManualShoppingItem(name: String, amount: Double, unit: String) {
        viewModelScope.launch {
            val item = ShoppingItem(
                id = "shop-${UUID.randomUUID()}",
                name = name.trim(),
                amount = amount,
                unit = unit.trim().ifBlank { "шт" }
            )
            repository.addShoppingItems(listOf(item))
        }
    }

    fun toggleShoppingItem(itemId: String) {
        viewModelScope.launch { repository.toggleShoppingItem(itemId) }
    }

    fun removeShoppingItem(itemId: String) {
        viewModelScope.launch { repository.removeShoppingItem(itemId) }
    }

    fun clearCheckedShoppingItems() {
        viewModelScope.launch { repository.clearCheckedShoppingItems() }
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
        if (uiState.value.preferences.timerNotificationsEnabled) {
            timerScheduler.scheduleCompletion(timer.id, timer.label, safeSeconds)
        }
        statusMessageFlow.value = "Таймер «${timer.label}» запущено"
    }

    fun toggleTimerPause(timerId: String) {
        var targetAfter: CookingTimer? = null
        timersFlow.update { list ->
            list.map { timer ->
                if (timer.id != timerId) {
                    timer
                } else {
                    val next = when (timer.status) {
                        TimerStatus.RUNNING -> timer.copy(status = TimerStatus.PAUSED)
                        TimerStatus.READY, TimerStatus.PAUSED -> timer.copy(status = TimerStatus.RUNNING)
                        TimerStatus.FINISHED -> timer.copy(
                            remainingSeconds = timer.totalSeconds,
                            status = TimerStatus.RUNNING
                        )
                    }
                    targetAfter = next
                    next
                }
            }
        }
        targetAfter?.let { timer ->
            if (timer.status == TimerStatus.RUNNING && uiState.value.preferences.timerNotificationsEnabled) {
                timerScheduler.scheduleCompletion(timer.id, timer.label, timer.remainingSeconds)
            } else {
                timerScheduler.cancelCompletion(timer.id)
            }
        }
    }

    fun resetTimer(timerId: String) {
        timerScheduler.cancelCompletion(timerId)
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
        var updatedTimer: CookingTimer? = null
        timersFlow.update { list ->
            list.map { timer ->
                if (timer.id == timerId) {
                    val newRemaining = timer.remainingSeconds + 60
                    val newTotal = maxOf(timer.totalSeconds, newRemaining)
                    val newStatus = if (timer.status == TimerStatus.FINISHED) TimerStatus.PAUSED else timer.status
                    val next = timer.copy(
                        totalSeconds = newTotal,
                        remainingSeconds = newRemaining,
                        status = newStatus
                    )
                    updatedTimer = next
                    next
                } else {
                    timer
                }
            }
        }
        updatedTimer?.let { timer ->
            if (timer.status == TimerStatus.RUNNING && uiState.value.preferences.timerNotificationsEnabled) {
                timerScheduler.scheduleCompletion(timer.id, timer.label, timer.remainingSeconds)
            }
        }
    }

    fun removeTimer(timerId: String) {
        timerScheduler.cancelCompletion(timerId)
        timersFlow.update { list -> list.filterNot { it.id == timerId } }
    }

    fun updatePreferences(preferences: UserPreferences) {
        viewModelScope.launch { repository.updatePreferences(preferences) }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.updateProfile(profile)
            statusMessageFlow.value = "Налаштування профілю збережено"
        }
    }

    fun checkServerHealth(serverUrl: String) {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = syncCoordinator.checkHealth(serverUrl)
            loadingFlow.value = false
            result.fold(
                onSuccess = { msg -> statusMessageFlow.value = msg },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Сервер синхронізації недоступний"
                }
            )
        }
    }

    fun registerOnServer(serverUrl: String, displayName: String, email: String, password: String) {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = syncCoordinator.register(serverUrl, displayName, email, password)
            loadingFlow.value = false
            result.fold(
                onSuccess = { summary ->
                    val desc = "Рецептів: ${summary.recipesSynced} · Обране: ${summary.favoritesSynced} · Покупки: ${summary.shoppingItemsSynced}"
                    lastSyncSummaryFlow.value = desc
                    statusMessageFlow.value = "Акаунт створено та синхронізовано із сервером"
                },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Помилка реєстрації на сервері"
                }
            )
        }
    }

    fun loginOnServer(serverUrl: String, email: String, password: String) {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = syncCoordinator.login(serverUrl, email, password)
            loadingFlow.value = false
            result.fold(
                onSuccess = { summary ->
                    val desc = "Рецептів: ${summary.recipesSynced} · Обране: ${summary.favoritesSynced} · Покупки: ${summary.shoppingItemsSynced}"
                    lastSyncSummaryFlow.value = desc
                    statusMessageFlow.value = "Вхід виконано та дані синхронізовано"
                },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Помилка входу на сервер"
                }
            )
        }
    }

    fun syncWithServer() {
        viewModelScope.launch {
            loadingFlow.value = true
            val result = syncCoordinator.syncNow()
            loadingFlow.value = false
            result.fold(
                onSuccess = { summary ->
                    val desc = "Рецептів: ${summary.recipesSynced} · Обране: ${summary.favoritesSynced} · Покупки: ${summary.shoppingItemsSynced}"
                    lastSyncSummaryFlow.value = desc
                    statusMessageFlow.value = "Синхронізацію успішно завершено"
                },
                onFailure = { err ->
                    statusMessageFlow.value = err.message ?: "Не вдалося синхронізувати дані"
                }
            )
        }
    }

    fun logoutFromServer() {
        viewModelScope.launch {
            syncCoordinator.logout()
            lastSyncSummaryFlow.value = null
            statusMessageFlow.value = "Виконано вихід, активовано локальний режим"
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val finishedNow = mutableListOf<CookingTimer>()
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
                                    val done = timer.copy(remainingSeconds = 0, status = TimerStatus.FINISHED)
                                    finishedNow.add(done)
                                    done
                                } else {
                                    timer.copy(remainingSeconds = next)
                                }
                            }
                        }
                    }
                }
                if (finishedNow.isNotEmpty() && uiState.value.preferences.timerNotificationsEnabled) {
                    finishedNow.forEach { timer ->
                        timerScheduler.cancelCompletion(timer.id)
                        timerScheduler.notifyImmediately(timer.id, timer.label)
                    }
                }
            }
        }
    }

    private data class BaseSnapshot(
        val recipes: List<Recipe>,
        val shopping: List<ShoppingItem>,
        val preferences: UserPreferences,
        val profile: UserProfile,
        val notes: Map<String, String>
    )

    private data class ControlsSnapshot(
        val discoverCategory: RecipeCategory?,
        val filter: RecipeFilterState,
        val timers: List<CookingTimer>,
        val isLoading: Boolean,
        val statusMessage: String?
    )

    companion object {
        fun factory(
            repository: RecipeRepository,
            timerScheduler: TimerNotificationScheduler,
            syncCoordinator: ServerSyncCoordinator = NoOpServerSyncCoordinator
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ReceptariyViewModel(repository, timerScheduler, syncCoordinator) as T
        }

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
