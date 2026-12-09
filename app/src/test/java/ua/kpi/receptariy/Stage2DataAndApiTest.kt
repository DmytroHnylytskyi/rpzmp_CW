package ua.kpi.receptariy

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.data.OfflineFirstRecipeRepository
import ua.kpi.receptariy.data.SeedRecipeCatalog
import ua.kpi.receptariy.data.local.db.CookingStepEntity
import ua.kpi.receptariy.data.local.db.IngredientEntity
import ua.kpi.receptariy.data.local.db.RecipeDao
import ua.kpi.receptariy.data.local.db.RecipeEntity
import ua.kpi.receptariy.data.local.db.RecipeEntityMapper
import ua.kpi.receptariy.data.local.db.RecipeNoteDao
import ua.kpi.receptariy.data.local.db.RecipeNoteEntity
import ua.kpi.receptariy.data.local.db.RecipeWithDetails
import ua.kpi.receptariy.data.local.db.ShoppingDao
import ua.kpi.receptariy.data.local.db.ShoppingItemEntity
import ua.kpi.receptariy.data.local.prefs.UserSettingsStorage
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile
import ua.kpi.receptariy.data.remote.MealDbItemDto
import ua.kpi.receptariy.data.remote.MealDbMapper
import ua.kpi.receptariy.data.remote.NetworkAvailabilityProvider
import ua.kpi.receptariy.data.remote.RemoteMealDataSource

/** Модульні тести шару Room, перетворення DTO TheMealDB та офлайн-репозиторію. */
class Stage2DataAndApiTest {

    @Test
    fun mealDbMapperConvertsDtoWithIngredientsStepsAndTimer() {
        val dto = sampleMealDto(id = "52982", name = "Spaghetti Carbonara", area = "Italian", category = "Pasta")
        val recipe = MealDbMapper.toDomain(dto)

        assertEquals("mealdb-52982", recipe.id)
        assertEquals("Італійська", recipe.cuisine)
        assertEquals(RecipeCategory.PASTA, recipe.category)
        assertEquals(2, recipe.ingredients.size)
        assertEquals(200.0, recipe.ingredients[0].amount, 0.01)
        assertEquals("g", recipe.ingredients[0].unit)
        assertEquals(0.5, recipe.ingredients[1].amount, 0.01)
        assertTrue(recipe.steps.any { it.timerSeconds == 10 * 60 })
        assertTrue(recipe.hasVideo)
    }

    @Test
    fun roomEntityMapperRoundTripsDomainRecipeWithoutDataLoss() {
        val original = SeedRecipeCatalog.initialRecipes().first()
        val (entity, ings, steps) = RecipeEntityMapper.toEntities(original, nowMs = 1_000L)
        val restored = RecipeEntityMapper.toDomain(RecipeWithDetails(entity, ings, steps))

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.category, restored.category)
        assertEquals(original.dietaryTags, restored.dietaryTags)
        assertEquals(original.ingredients.size, restored.ingredients.size)
        assertEquals(original.steps.size, restored.steps.size)
    }

    @Test
    fun offlineRepositorySeedsInitialCatalogOnce() = runTest {
        val repo = buildRepository(online = true, remoteMeals = emptyList())
        repo.ensureInitialized()
        val countAfterFirst = repo.observeRecipes().first().size
        assertEquals(SeedRecipeCatalog.initialRecipes().size, countAfterFirst)

        repo.ensureInitialized()
        assertEquals(countAfterFirst, repo.observeRecipes().first().size)
    }

    @Test
    fun searchOnlineCachesRemoteMealsAndPreservesFavorites() = runTest {
        val dto = sampleMealDto(id = "99001", name = "Tomato Soup", area = "Ukrainian", category = "Side")
        val repo = buildRepository(online = true, remoteMeals = listOf(dto))

        val firstRes = repo.searchOnlineAndCache("tomato")
        assertTrue(firstRes.isSuccess)
        assertEquals(1, firstRes.getOrNull())

        repo.toggleFavorite("mealdb-99001")
        assertTrue(repo.observeRecipes().first().first { it.id == "mealdb-99001" }.isFavorite)

        repo.searchOnlineAndCache("tomato")
        assertTrue(repo.observeRecipes().first().first { it.id == "mealdb-99001" }.isFavorite)
    }

    @Test
    fun searchOnlineReturnsFailureWhenOffline() = runTest {
        val repo = buildRepository(online = false, remoteMeals = emptyList())
        val res = repo.searchOnlineAndCache("pasta")
        assertTrue(res.isFailure)
    }

    @Test
    fun offlineRepositoryPersistsNotesAndMergesShoppingDuplicates() = runTest {
        val repo = buildRepository(online = true, remoteMeals = emptyList())
        repo.ensureInitialized()

        repo.saveRecipeNote("rec-borsch", "Додати трохи більше часнику")
        assertEquals("Додати трохи більше часнику", repo.observeRecipeNotes().first()["rec-borsch"])

        repo.addShoppingItems(
            listOf(
                ShoppingItem("s1", "Пармезан", 50.0, "г", IngredientGroup.DAIRY),
                ShoppingItem("s2", "Пармезан", 70.0, "г", IngredientGroup.DAIRY)
            )
        )
        val merged = repo.observeShoppingList().first().first { it.name == "Пармезан" }
        assertEquals(120.0, merged.amount, 0.001)
    }

    private fun buildRepository(
        online: Boolean,
        remoteMeals: List<MealDbItemDto>
    ): OfflineFirstRecipeRepository = OfflineFirstRecipeRepository(
        recipeDao = FakeRecipeDao(),
        shoppingDao = FakeShoppingDao(),
        noteDao = FakeNoteDao(),
        settingsStorage = FakeSettingsStorage(),
        remoteDataSource = object : RemoteMealDataSource {
            override suspend fun searchMeals(query: String): List<MealDbItemDto> = remoteMeals
            override suspend fun fetchRandomMeal(): MealDbItemDto? = remoteMeals.firstOrNull()
        },
        networkProvider = object : NetworkAvailabilityProvider {
            override fun isOnline(): Boolean = online
        },
        clock = { 10_000L }
    )

    private fun sampleMealDto(
        id: String,
        name: String,
        area: String,
        category: String
    ): MealDbItemDto = MealDbItemDto(
        idMeal = id,
        strMeal = name,
        strCategory = category,
        strArea = area,
        strInstructions = "Boil pasta in salted water for 10 minutes.\nMix eggs with grated cheese and combine.",
        strMealThumb = "https://www.themealdb.com/images/media/meals/llcbn01574260722.jpg",
        strTags = "Pasta,Quick",
        strYoutube = "https://www.youtube.com/watch?v=_T6jkRvhlkk",
        strSource = "https://www.themealdb.com",
        strIngredient1 = "Spaghetti",
        strIngredient2 = "Cream",
        strIngredient3 = null, strIngredient4 = null, strIngredient5 = null,
        strIngredient6 = null, strIngredient7 = null, strIngredient8 = null,
        strIngredient9 = null, strIngredient10 = null, strIngredient11 = null,
        strIngredient12 = null, strIngredient13 = null, strIngredient14 = null,
        strIngredient15 = null, strIngredient16 = null, strIngredient17 = null,
        strIngredient18 = null, strIngredient19 = null, strIngredient20 = null,
        strMeasure1 = "200 g",
        strMeasure2 = "1/2 cup",
        strMeasure3 = null, strMeasure4 = null, strMeasure5 = null,
        strMeasure6 = null, strMeasure7 = null, strMeasure8 = null,
        strMeasure9 = null, strMeasure10 = null, strMeasure11 = null,
        strMeasure12 = null, strMeasure13 = null, strMeasure14 = null,
        strMeasure15 = null, strMeasure16 = null, strMeasure17 = null,
        strMeasure18 = null, strMeasure19 = null, strMeasure20 = null
    )
}

private class FakeRecipeDao : RecipeDao {
    private val recipes = MutableStateFlow<Map<String, RecipeEntity>>(emptyMap())
    private val ingredients = MutableStateFlow<Map<String, List<IngredientEntity>>>(emptyMap())
    private val steps = MutableStateFlow<Map<String, List<CookingStepEntity>>>(emptyMap())

    override fun observeAllWithDetails(): Flow<List<RecipeWithDetails>> =
        recipes.map { map ->
            map.values.map { r ->
                RecipeWithDetails(
                    recipe = r,
                    ingredients = ingredients.value[r.id].orEmpty(),
                    steps = steps.value[r.id].orEmpty()
                )
            }
        }

    override suspend fun findWithDetails(recipeId: String): RecipeWithDetails? =
        recipes.value[recipeId]?.let { r ->
            RecipeWithDetails(r, ingredients.value[recipeId].orEmpty(), steps.value[recipeId].orEmpty())
        }

    override suspend fun countRecipes(): Int = recipes.value.size

    override suspend fun upsertRecipe(recipe: RecipeEntity) {
        recipes.update { it + (recipe.id to recipe) }
    }

    override suspend fun insertIngredients(ingredients: List<IngredientEntity>) {
        ingredients.groupBy { it.recipeId }.forEach { (rid, list) ->
            this.ingredients.update { it + (rid to list) }
        }
    }

    override suspend fun insertSteps(steps: List<CookingStepEntity>) {
        steps.groupBy { it.recipeId }.forEach { (rid, list) ->
            this.steps.update { it + (rid to list) }
        }
    }

    override suspend fun deleteIngredientsForRecipe(recipeId: String) {
        ingredients.update { it - recipeId }
    }

    override suspend fun deleteStepsForRecipe(recipeId: String) {
        steps.update { it - recipeId }
    }

    override suspend fun toggleFavorite(recipeId: String, nowMs: Long) {
        recipes.update { map ->
            val target = map[recipeId] ?: return@update map
            map + (recipeId to target.copy(isFavorite = !target.isFavorite, updatedAtMs = nowMs))
        }
    }

    override suspend fun deleteRecipeById(recipeId: String) {
        recipes.update { it - recipeId }
        ingredients.update { it - recipeId }
        steps.update { it - recipeId }
    }
}

private class FakeShoppingDao : ShoppingDao {
    private val items = MutableStateFlow<Map<String, ShoppingItemEntity>>(emptyMap())

    override fun observeAll(): Flow<List<ShoppingItemEntity>> =
        items.map { it.values.toList() }

    override suspend fun getActiveOnce(): List<ShoppingItemEntity> =
        items.value.values.filterNot { it.isChecked }

    override suspend fun countItems(): Int = items.value.size

    override suspend fun upsertAll(items: List<ShoppingItemEntity>) {
        this.items.update { map -> map + items.associateBy { it.id } }
    }

    override suspend fun toggleChecked(itemId: String) {
        items.update { map ->
            val target = map[itemId] ?: return@update map
            map + (itemId to target.copy(isChecked = !target.isChecked))
        }
    }

    override suspend fun deleteById(itemId: String) {
        items.update { it - itemId }
    }

    override suspend fun clearChecked() {
        items.update { map -> map.filterValues { !it.isChecked } }
    }
}

private class FakeNoteDao : RecipeNoteDao {
    private val notes = MutableStateFlow<Map<String, RecipeNoteEntity>>(emptyMap())
    override fun observeAll(): Flow<List<RecipeNoteEntity>> = notes.map { it.values.toList() }
    override suspend fun upsert(note: RecipeNoteEntity) {
        notes.update { it + (note.recipeId to note) }
    }
}

private class FakeSettingsStorage : UserSettingsStorage {
    private val prefs = MutableStateFlow(UserPreferences())
    private val profile = MutableStateFlow(UserProfile())
    private var token: String? = null
    override fun observePreferences(): Flow<UserPreferences> = prefs
    override fun observeProfile(): Flow<UserProfile> = profile
    override suspend fun savePreferences(preferences: UserPreferences) { prefs.value = preferences }
    override suspend fun saveProfile(profile: UserProfile) { this.profile.value = profile }
    override suspend fun saveAuthToken(token: String?) { this.token = token }
    override suspend fun readAuthToken(): String? = token
}
