package ua.kpi.receptariy.data.remote

import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import ua.kpi.receptariy.data.model.CookingStep
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.UserPreferences
import java.util.concurrent.TimeUnit

/** Відповідь діагностики стану серверного модуля Ktor. */
data class ServerHealthDto(
    val status: String = "",
    val service: String = "",
    val version: String = "",
    val storageEngine: String = "",
    val timestampMs: Long = 0L
)

/** Структурована відповідь сервера про помилку запиту. */
data class ServerErrorDto(
    val code: Int = 0,
    val message: String = ""
)

/** Запит на реєстрацію користувача на сервері. */
data class ServerRegisterRequest(
    val displayName: String,
    val email: String,
    val password: String
)

/** Запит на вхід користувача на сервері. */
data class ServerLoginRequest(
    val email: String,
    val password: String
)

/** Відповідь автентифікації сервера з JWT-токеном. */
data class ServerAuthResponse(
    val token: String,
    val userId: String,
    val displayName: String,
    val email: String
)

/** DTO інгредієнта для обміну із сервером Ktor. */
data class ServerIngredientDto(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: String,
    val isOptional: Boolean = false
)

/** DTO кроку приготування для обміну із сервером Ktor. */
data class ServerStepDto(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val timerSeconds: Int = 0,
    val tip: String = ""
)

/** DTO рецепта для клієнт-серверної синхронізації. */
data class ServerRecipeDto(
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
    val ingredients: List<ServerIngredientDto> = emptyList(),
    val steps: List<ServerStepDto> = emptyList()
)

/** DTO синхронізації обраних рецептів. */
data class ServerFavoritesPayload(
    val recipeIds: List<String> = emptyList()
)

/** DTO синхронізації налаштувань користувача. */
data class ServerPreferencesDto(
    val preferredDiet: String? = null,
    val excludedIngredients: List<String> = emptyList(),
    val favoriteCuisines: List<String> = emptyList(),
    val defaultServings: Int = 2,
    val timerNotificationsEnabled: Boolean = true,
    val keepScreenOnWhileCooking: Boolean = true,
    val hideExcludedByDefault: Boolean = false
)

/** DTO позиції списку покупок для клієнт-серверної синхронізації. */
data class ServerShoppingItemDto(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: String,
    val recipeTitle: String = "",
    val isChecked: Boolean = false
)

/** Retrofit-контракт взаємодії з REST API серверного модуля :server. */
interface ReceptariyServerApi {

    @GET("api/health")
    suspend fun health(): ServerHealthDto

    @POST("api/auth/register")
    suspend fun register(@Body request: ServerRegisterRequest): ServerAuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: ServerLoginRequest): ServerAuthResponse

    @GET("api/recipes")
    suspend fun getRecipes(@Header("Authorization") bearer: String): List<ServerRecipeDto>

    @POST("api/recipes")
    suspend fun upsertRecipe(
        @Header("Authorization") bearer: String,
        @Body recipe: ServerRecipeDto
    ): ServerRecipeDto

    @DELETE("api/recipes/{id}")
    suspend fun deleteRecipe(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Map<String, Any>

    @GET("api/favorites")
    suspend fun getFavorites(@Header("Authorization") bearer: String): ServerFavoritesPayload

    @PUT("api/favorites")
    suspend fun replaceFavorites(
        @Header("Authorization") bearer: String,
        @Body payload: ServerFavoritesPayload
    ): ServerFavoritesPayload

    @GET("api/preferences")
    suspend fun getPreferences(@Header("Authorization") bearer: String): ServerPreferencesDto

    @PUT("api/preferences")
    suspend fun savePreferences(
        @Header("Authorization") bearer: String,
        @Body payload: ServerPreferencesDto
    ): ServerPreferencesDto

    @GET("api/shopping-list")
    suspend fun getShoppingList(@Header("Authorization") bearer: String): List<ServerShoppingItemDto>

    @PUT("api/shopping-list")
    suspend fun replaceShoppingList(
        @Header("Authorization") bearer: String,
        @Body items: List<ServerShoppingItemDto>
    ): List<ServerShoppingItemDto>
}

/** Абстракція клієнта серверної синхронізації для підтримки модульного тестування. */
interface ServerApiClient {
    suspend fun checkHealth(baseUrl: String): ServerHealthDto
    suspend fun register(baseUrl: String, displayName: String, email: String, password: String): ServerAuthResponse
    suspend fun login(baseUrl: String, email: String, password: String): ServerAuthResponse
    suspend fun getRecipes(baseUrl: String, token: String): List<ServerRecipeDto>
    suspend fun upsertRecipe(baseUrl: String, token: String, recipe: ServerRecipeDto): ServerRecipeDto
    suspend fun getFavorites(baseUrl: String, token: String): List<String>
    suspend fun replaceFavorites(baseUrl: String, token: String, ids: List<String>): List<String>
    suspend fun getPreferences(baseUrl: String, token: String): ServerPreferencesDto
    suspend fun savePreferences(baseUrl: String, token: String, prefs: ServerPreferencesDto): ServerPreferencesDto
    suspend fun getShoppingList(baseUrl: String, token: String): List<ServerShoppingItemDto>
    suspend fun replaceShoppingList(baseUrl: String, token: String, items: List<ServerShoppingItemDto>): List<ServerShoppingItemDto>
}

/** Реалізація клієнта серверної синхронізації на стеку Retrofit2 та OkHttp3. */
class RetrofitServerApiClient : ServerApiClient {

    private val gson = Gson()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun api(baseUrl: String): ReceptariyServerApi {
        val trimmed = baseUrl.trim().ifBlank { "http://127.0.0.1:8080/" }
        val normalized = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ReceptariyServerApi::class.java)
    }

    private fun bearer(token: String): String = "Bearer $token"

    private inline fun <T> execute(block: () -> T): T = try {
        block()
    } catch (ex: HttpException) {
        val raw = ex.response()?.errorBody()?.string().orEmpty()
        val parsed = runCatching { gson.fromJson(raw, ServerErrorDto::class.java) }.getOrNull()
        val msg = parsed?.message?.takeIf { it.isNotBlank() } ?: "Помилка сервера (HTTP ${ex.code()})"
        throw IllegalStateException(msg, ex)
    }

    override suspend fun checkHealth(baseUrl: String): ServerHealthDto =
        execute { api(baseUrl).health() }

    override suspend fun register(
        baseUrl: String,
        displayName: String,
        email: String,
        password: String
    ): ServerAuthResponse = execute {
        api(baseUrl).register(ServerRegisterRequest(displayName, email, password))
    }

    override suspend fun login(
        baseUrl: String,
        email: String,
        password: String
    ): ServerAuthResponse = execute {
        api(baseUrl).login(ServerLoginRequest(email, password))
    }

    override suspend fun getRecipes(baseUrl: String, token: String): List<ServerRecipeDto> =
        execute { api(baseUrl).getRecipes(bearer(token)) }

    override suspend fun upsertRecipe(
        baseUrl: String,
        token: String,
        recipe: ServerRecipeDto
    ): ServerRecipeDto = execute { api(baseUrl).upsertRecipe(bearer(token), recipe) }

    override suspend fun getFavorites(baseUrl: String, token: String): List<String> =
        execute { api(baseUrl).getFavorites(bearer(token)).recipeIds }

    override suspend fun replaceFavorites(
        baseUrl: String,
        token: String,
        ids: List<String>
    ): List<String> = execute {
        api(baseUrl).replaceFavorites(bearer(token), ServerFavoritesPayload(ids)).recipeIds
    }

    override suspend fun getPreferences(baseUrl: String, token: String): ServerPreferencesDto =
        execute { api(baseUrl).getPreferences(bearer(token)) }

    override suspend fun savePreferences(
        baseUrl: String,
        token: String,
        prefs: ServerPreferencesDto
    ): ServerPreferencesDto = execute { api(baseUrl).savePreferences(bearer(token), prefs) }

    override suspend fun getShoppingList(baseUrl: String, token: String): List<ServerShoppingItemDto> =
        execute { api(baseUrl).getShoppingList(bearer(token)) }

    override suspend fun replaceShoppingList(
        baseUrl: String,
        token: String,
        items: List<ServerShoppingItemDto>
    ): List<ServerShoppingItemDto> = execute {
        api(baseUrl).replaceShoppingList(bearer(token), items)
    }
}

/** Перетворювач доменних моделей застосунку у серверні DTO та у зворотному напрямі. */
object ServerSyncMapper {

    fun recipeToDto(recipe: Recipe): ServerRecipeDto = ServerRecipeDto(
        id = recipe.id,
        title = recipe.title,
        subtitle = recipe.subtitle,
        description = recipe.description,
        category = recipe.category.name,
        cuisine = recipe.cuisine,
        difficulty = recipe.difficulty.name,
        prepTimeMinutes = recipe.prepTimeMinutes,
        cookTimeMinutes = recipe.cookTimeMinutes,
        defaultServings = recipe.defaultServings,
        caloriesPerServing = recipe.caloriesPerServing,
        proteinGrams = recipe.proteinGrams,
        fatGrams = recipe.fatGrams,
        carbsGrams = recipe.carbsGrams,
        imageUrl = recipe.imageUrl,
        videoUrl = recipe.videoUrl,
        sourceName = recipe.sourceName,
        sourceUrl = recipe.sourceUrl,
        rating = recipe.rating,
        dietaryTags = recipe.dietaryTags.map { it.name },
        ingredients = recipe.ingredients.map { ing ->
            ServerIngredientDto(
                id = ing.id,
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                group = ing.group.name,
                isOptional = ing.isOptional
            )
        },
        steps = recipe.steps.map { step ->
            ServerStepDto(
                stepNumber = step.stepNumber,
                title = step.title,
                instruction = step.instruction,
                timerSeconds = step.timerSeconds,
                tip = step.tip
            )
        }
    )

    fun recipeFromDto(dto: ServerRecipeDto, isFavorite: Boolean): Recipe = Recipe(
        id = dto.id,
        title = dto.title,
        subtitle = dto.subtitle,
        description = dto.description,
        category = RecipeCategory.entries.firstOrNull { it.name == dto.category } ?: RecipeCategory.MAIN_COURSE,
        cuisine = dto.cuisine.ifBlank { "Міжнародна" },
        difficulty = DifficultyLevel.entries.firstOrNull { it.name == dto.difficulty } ?: DifficultyLevel.MEDIUM,
        prepTimeMinutes = dto.prepTimeMinutes,
        cookTimeMinutes = dto.cookTimeMinutes,
        defaultServings = dto.defaultServings.coerceAtLeast(1),
        caloriesPerServing = dto.caloriesPerServing,
        proteinGrams = dto.proteinGrams,
        fatGrams = dto.fatGrams,
        carbsGrams = dto.carbsGrams,
        imageUrl = dto.imageUrl,
        videoUrl = dto.videoUrl,
        sourceName = dto.sourceName.ifBlank { "Сервер Рецептарій" },
        sourceUrl = dto.sourceUrl,
        isFavorite = isFavorite,
        isUserCreated = true,
        rating = dto.rating,
        dietaryTags = dto.dietaryTags.mapNotNull { tag ->
            DietaryTag.entries.firstOrNull { it.name == tag }
        }.toSet(),
        ingredients = dto.ingredients.map { ing ->
            Ingredient(
                id = ing.id,
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                group = IngredientGroup.entries.firstOrNull { it.name == ing.group } ?: IngredientGroup.GROCERY,
                isOptional = ing.isOptional
            )
        },
        steps = dto.steps.map { step ->
            CookingStep(
                stepNumber = step.stepNumber,
                title = step.title,
                instruction = step.instruction,
                timerSeconds = step.timerSeconds,
                tip = step.tip
            )
        }
    )

    fun preferencesToDto(prefs: UserPreferences): ServerPreferencesDto = ServerPreferencesDto(
        preferredDiet = prefs.preferredDiet?.name,
        excludedIngredients = prefs.excludedIngredients.toList().sorted(),
        favoriteCuisines = prefs.favoriteCuisines.toList().sorted(),
        defaultServings = prefs.defaultServings,
        timerNotificationsEnabled = prefs.timerNotificationsEnabled,
        keepScreenOnWhileCooking = prefs.keepScreenOnWhileCooking,
        hideExcludedByDefault = prefs.hideExcludedByDefault
    )

    fun shoppingToDto(item: ShoppingItem): ServerShoppingItemDto = ServerShoppingItemDto(
        id = item.id,
        name = item.name,
        amount = item.amount,
        unit = item.unit,
        group = item.group.name,
        recipeTitle = item.recipeTitle,
        isChecked = item.isChecked
    )
}
