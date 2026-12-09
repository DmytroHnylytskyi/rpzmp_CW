package ua.kpi.receptariy.server.model

/** Відповідь діагностичного ендпоінта стану сервера. */
data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
    val storageEngine: String,
    val timestampMs: Long
)

/** Опис структури підтримуваних REST-маршрутів сервера. */
data class ApiInfoResponse(
    val service: String,
    val version: String,
    val endpoints: List<String>
)

/** Стандартна відповідь сервера про помилку обробки запиту. */
data class ApiErrorResponse(
    val code: Int,
    val message: String
)

/** Запит на реєстрацію облікового запису користувача. */
data class RegisterRequest(
    val displayName: String,
    val email: String,
    val password: String
)

/** Запит на автентифікацію користувача. */
data class LoginRequest(
    val email: String,
    val password: String
)

/** Відповідь після успішної автентифікації з JWT-токеном. */
data class AuthResponse(
    val token: String,
    val userId: String,
    val displayName: String,
    val email: String
)

/** DTO інгредієнта у REST-контракті синхронізації. */
data class IngredientDto(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: String,
    val isOptional: Boolean = false
)

/** DTO кроку приготування у REST-контракті синхронізації. */
data class CookingStepDto(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val timerSeconds: Int = 0,
    val tip: String = ""
)

/** DTO кулінарного рецепта для клієнт-серверного обміну. */
data class RecipeDto(
    val id: String,
    val ownerId: String = "",
    val title: String,
    val subtitle: String,
    val description: String,
    val category: String,
    val cuisine: String,
    val difficulty: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val defaultServings: Int,
    val caloriesPerServing: Int,
    val proteinGrams: Int,
    val fatGrams: Int,
    val carbsGrams: Int,
    val imageUrl: String = "",
    val videoUrl: String = "",
    val sourceName: String = "Сервер Рецептарій",
    val sourceUrl: String = "",
    val rating: Double = 5.0,
    val dietaryTags: List<String> = emptyList(),
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<CookingStepDto> = emptyList()
)

/** DTO синхронізації обраних рецептів користувача. */
data class FavoritesSyncPayload(
    val recipeIds: List<String>
)

/** DTO синхронізації кулінарних уподобань користувача. */
data class PreferencesDto(
    val preferredDiet: String? = null,
    val excludedIngredients: List<String> = emptyList(),
    val favoriteCuisines: List<String> = emptyList(),
    val defaultServings: Int = 2,
    val timerNotificationsEnabled: Boolean = true,
    val keepScreenOnWhileCooking: Boolean = true,
    val hideExcludedByDefault: Boolean = false
)

/** DTO позиції списку покупок для клієнт-серверної синхронізації. */
data class ShoppingItemDto(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: String,
    val recipeTitle: String = "",
    val isChecked: Boolean = false
)

/** Запит на збереження особистої оцінки та коментаря до рецепта. */
data class ReviewRequest(
    val rating: Int,
    val comment: String
)

/** DTO збереженого відгуку користувача на сервері. */
data class ReviewDto(
    val id: String,
    val recipeId: String,
    val userId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAtMs: Long
)
