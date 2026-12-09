package ua.kpi.receptariy.data.model

import java.util.Locale

/** Стан життєвого циклу кухонного таймера. */
enum class TimerStatus(val title: String) {
    READY("Готовий"),
    RUNNING("Активний"),
    PAUSED("Пауза"),
    FINISHED("Завершено")
}

/** Модель кухонного таймера для супроводу етапів приготування. */
data class CookingTimer(
    val id: String,
    val label: String,
    val recipeId: String? = null,
    val totalSeconds: Int,
    val remainingSeconds: Int = totalSeconds,
    val status: TimerStatus = TimerStatus.READY
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    fun formattedRemaining(): String {
        val clamped = remainingSeconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}

/** Елемент списку покупок користувача. */
data class ShoppingItem(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: IngredientGroup = IngredientGroup.OTHER,
    val recipeTitle: String = "",
    val isChecked: Boolean = false
)

/** Критерій сортування каталогу рецептів. */
enum class RecipeSortOrder(val title: String) {
    RATING_DESC("За рейтингом"),
    TIME_ASC("Швидші спочатку"),
    TIME_DESC("Довші спочатку"),
    CALORIES_ASC("Менше калорій"),
    TITLE_ASC("За назвою (А–Я)")
}

/** Стан пошуку та багаторівневої фільтрації каталогу рецептів. */
data class RecipeFilterState(
    val query: String = "",
    val ingredientQuery: String = "",
    val category: RecipeCategory? = null,
    val cuisine: String? = null,
    val difficulty: DifficultyLevel? = null,
    val dietaryTag: DietaryTag? = null,
    val maxTimeMinutes: Int? = null,
    val onlyUserCreated: Boolean = false,
    val onlyWithVideo: Boolean = false,
    val sortOrder: RecipeSortOrder = RecipeSortOrder.RATING_DESC
) {
    val activeFilterCount: Int
        get() = listOf(
            ingredientQuery.isNotBlank(),
            category != null,
            cuisine != null,
            difficulty != null,
            dietaryTag != null,
            maxTimeMinutes != null,
            onlyUserCreated,
            onlyWithVideo
        ).count { it }
}

/** Модель індивідуальних кулінарних уподобань користувача. */
data class UserPreferences(
    val preferredDiet: DietaryTag? = null,
    val excludedIngredients: Set<String> = emptySet(),
    val favoriteCuisines: Set<String> = setOf("Українська", "Італійська"),
    val defaultServings: Int = 2,
    val timerNotificationsEnabled: Boolean = true,
    val keepScreenOnWhileCooking: Boolean = true,
    val hideExcludedByDefault: Boolean = false
)

/** Стан синхронізації клієнтських даних із сервером. */
enum class SyncState(val title: String) {
    LOCAL_ONLY("Локальний режим"),
    SYNCED("Синхронізовано"),
    SYNCING("Синхронізація"),
    OFFLINE_ERROR("Сервер недоступний")
}

/** Профіль користувача та параметри підключення до серверної частини. */
data class UserProfile(
    val id: String = "local-guest",
    val displayName: String = "Локальний профіль",
    val email: String = "",
    val isAuthenticated: Boolean = false,
    val serverUrl: String = "http://127.0.0.1:8080/",
    val syncState: SyncState = SyncState.LOCAL_ONLY
)
