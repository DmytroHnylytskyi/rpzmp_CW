package ua.kpi.receptariy.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ua.kpi.receptariy.data.local.db.RecipeDao
import ua.kpi.receptariy.data.local.db.RecipeEntityMapper
import ua.kpi.receptariy.data.local.db.RecipeNoteDao
import ua.kpi.receptariy.data.local.db.RecipeNoteEntity
import ua.kpi.receptariy.data.local.db.ShoppingDao
import ua.kpi.receptariy.data.local.prefs.UserSettingsStorage
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile
import ua.kpi.receptariy.data.remote.MealDbMapper
import ua.kpi.receptariy.data.remote.NetworkAvailabilityProvider
import ua.kpi.receptariy.data.remote.RemoteMealDataSource

/** Контракт доступу до даних каталогу рецептів, нотаток, покупок і зовнішнього API. */
interface RecipeRepository {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeShoppingList(): Flow<List<ShoppingItem>>
    fun observePreferences(): Flow<UserPreferences>
    fun observeProfile(): Flow<UserProfile>
    fun observeRecipeNotes(): Flow<Map<String, String>>

    suspend fun ensureInitialized()
    suspend fun toggleFavorite(recipeId: String)
    suspend fun upsertRecipe(recipe: Recipe)
    suspend fun deleteRecipe(recipeId: String)
    suspend fun addShoppingItems(items: List<ShoppingItem>)
    suspend fun toggleShoppingItem(itemId: String)
    suspend fun removeShoppingItem(itemId: String)
    suspend fun clearCheckedShoppingItems()
    suspend fun updatePreferences(preferences: UserPreferences)
    suspend fun updateProfile(profile: UserProfile)
    suspend fun saveRecipeNote(recipeId: String, noteText: String)
    suspend fun searchOnlineAndCache(query: String): Result<Int>
    suspend fun fetchRandomOnlineRecipe(): Result<Recipe>
}

/** Офлайн-орієнтований репозиторій із локальною БД Room, DataStore та інтеграцією TheMealDB API. */
class OfflineFirstRecipeRepository(
    private val recipeDao: RecipeDao,
    private val shoppingDao: ShoppingDao,
    private val noteDao: RecipeNoteDao,
    private val settingsStorage: UserSettingsStorage,
    private val remoteDataSource: RemoteMealDataSource,
    private val networkProvider: NetworkAvailabilityProvider,
    private val clock: () -> Long = System::currentTimeMillis
) : RecipeRepository {

    override fun observeRecipes(): Flow<List<Recipe>> =
        recipeDao.observeAllWithDetails().map { list ->
            list.map(RecipeEntityMapper::toDomain)
        }

    override fun observeShoppingList(): Flow<List<ShoppingItem>> =
        shoppingDao.observeAll().map { list ->
            list.map(RecipeEntityMapper::shoppingToDomain)
        }

    override fun observePreferences(): Flow<UserPreferences> =
        settingsStorage.observePreferences()

    override fun observeProfile(): Flow<UserProfile> =
        settingsStorage.observeProfile()

    override fun observeRecipeNotes(): Flow<Map<String, String>> =
        noteDao.observeAll().map { notes -> notes.associate { it.recipeId to it.noteText } }

    override suspend fun ensureInitialized() {
        val now = clock()
        if (recipeDao.countRecipes() == 0) {
            SeedRecipeCatalog.initialRecipes().forEachIndexed { idx, recipe ->
                val (entity, ings, steps) = RecipeEntityMapper.toEntities(recipe, now - idx * 1_000L)
                recipeDao.upsertRecipeWithDetails(entity, ings, steps)
            }
        }
        if (shoppingDao.countItems() == 0) {
            val initialShopping = SeedRecipeCatalog.initialShoppingList().mapIndexed { idx, item ->
                RecipeEntityMapper.shoppingToEntity(item, now - idx * 1_000L)
            }
            shoppingDao.upsertAll(initialShopping)
        }
    }

    override suspend fun toggleFavorite(recipeId: String) {
        recipeDao.toggleFavorite(recipeId, clock())
    }

    override suspend fun upsertRecipe(recipe: Recipe) {
        val (entity, ings, steps) = RecipeEntityMapper.toEntities(recipe, clock())
        recipeDao.upsertRecipeWithDetails(entity, ings, steps)
    }

    override suspend fun deleteRecipe(recipeId: String) {
        recipeDao.deleteRecipeById(recipeId)
    }

    override suspend fun addShoppingItems(items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        val existing = shoppingDao.getActiveOnce().toMutableList()
        val toSave = mutableListOf<ua.kpi.receptariy.data.local.db.ShoppingItemEntity>()
        val now = clock()

        items.forEachIndexed { idx, incoming ->
            val match = existing.firstOrNull {
                it.name.equals(incoming.name, ignoreCase = true) &&
                    it.unit.equals(incoming.unit, ignoreCase = true)
            }
            if (match != null) {
                val merged = match.copy(amount = match.amount + incoming.amount)
                existing.remove(match)
                existing.add(merged)
                toSave.add(merged)
            } else {
                val entity = RecipeEntityMapper.shoppingToEntity(incoming, now + idx)
                existing.add(entity)
                toSave.add(entity)
            }
        }
        shoppingDao.upsertAll(toSave)
    }

    override suspend fun toggleShoppingItem(itemId: String) {
        shoppingDao.toggleChecked(itemId)
    }

    override suspend fun removeShoppingItem(itemId: String) {
        shoppingDao.deleteById(itemId)
    }

    override suspend fun clearCheckedShoppingItems() {
        shoppingDao.clearChecked()
    }

    override suspend fun updatePreferences(preferences: UserPreferences) {
        settingsStorage.savePreferences(preferences)
    }

    override suspend fun updateProfile(profile: UserProfile) {
        settingsStorage.saveProfile(profile)
    }

    override suspend fun saveRecipeNote(recipeId: String, noteText: String) {
        noteDao.upsert(
            RecipeNoteEntity(
                recipeId = recipeId,
                noteText = noteText.trim(),
                personalRating = 5,
                updatedAtMs = clock()
            )
        )
    }

    override suspend fun searchOnlineAndCache(query: String): Result<Int> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Введіть запит англійською або назвою страви для онлайн-пошуку"))
        }
        if (!networkProvider.isOnline()) {
            return Result.failure(IllegalStateException("Відсутнє підключення до інтернету. Використовується локальна база даних."))
        }
        return runCatching {
            val remoteDtos = remoteDataSource.searchMeals(trimmed)
            val now = clock()
            remoteDtos.forEachIndexed { idx, dto ->
                val recipeId = "mealdb-${dto.idMeal?.trim().orEmpty()}"
                val existingFav = recipeDao.findWithDetails(recipeId)?.recipe?.isFavorite ?: false
                val domain = MealDbMapper.toDomain(dto, existingFavorite = existingFav)
                val (entity, ings, steps) = RecipeEntityMapper.toEntities(domain, now + idx)
                recipeDao.upsertRecipeWithDetails(entity, ings, steps)
            }
            remoteDtos.size
        }
    }

    override suspend fun fetchRandomOnlineRecipe(): Result<Recipe> {
        if (!networkProvider.isOnline()) {
            return Result.failure(IllegalStateException("Мережа недоступна. Перевірте інтернет-з'єднання."))
        }
        return runCatching {
            val dto = remoteDataSource.fetchRandomMeal()
                ?: throw IllegalStateException("Зовнішній сервіс не повернув рецепт")
            val recipeId = "mealdb-${dto.idMeal?.trim().orEmpty()}"
            val existingFav = recipeDao.findWithDetails(recipeId)?.recipe?.isFavorite ?: false
            val domain = MealDbMapper.toDomain(dto, existingFavorite = existingFav)
            val (entity, ings, steps) = RecipeEntityMapper.toEntities(domain, clock())
            recipeDao.upsertRecipeWithDetails(entity, ings, steps)
            domain
        }
    }
}

/** Локальна оперативна реалізація репозиторію для модульного тестування без Android SDK. */
class InMemoryRecipeRepository(
    initialRecipes: List<Recipe> = SeedRecipeCatalog.initialRecipes()
) : RecipeRepository {

    private val recipesFlow = MutableStateFlow(initialRecipes)
    private val shoppingFlow = MutableStateFlow(SeedRecipeCatalog.initialShoppingList())
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    private val profileFlow = MutableStateFlow(UserProfile())
    private val notesFlow = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observeRecipes(): Flow<List<Recipe>> = recipesFlow.asStateFlow()
    override fun observeShoppingList(): Flow<List<ShoppingItem>> = shoppingFlow.asStateFlow()
    override fun observePreferences(): Flow<UserPreferences> = preferencesFlow.asStateFlow()
    override fun observeProfile(): Flow<UserProfile> = profileFlow.asStateFlow()
    override fun observeRecipeNotes(): Flow<Map<String, String>> = notesFlow.asStateFlow()

    override suspend fun ensureInitialized() = Unit

    override suspend fun toggleFavorite(recipeId: String) {
        recipesFlow.update { list ->
            list.map { recipe ->
                if (recipe.id == recipeId) recipe.copy(isFavorite = !recipe.isFavorite) else recipe
            }
        }
    }

    override suspend fun upsertRecipe(recipe: Recipe) {
        recipesFlow.update { list ->
            val exists = list.any { it.id == recipe.id }
            if (exists) list.map { if (it.id == recipe.id) recipe else it } else listOf(recipe) + list
        }
    }

    override suspend fun deleteRecipe(recipeId: String) {
        recipesFlow.update { list -> list.filterNot { it.id == recipeId } }
    }

    override suspend fun addShoppingItems(items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        shoppingFlow.update { current ->
            val updated = current.toMutableList()
            items.forEach { incoming ->
                val existingIndex = updated.indexOfFirst {
                    it.name.equals(incoming.name, ignoreCase = true) &&
                        it.unit.equals(incoming.unit, ignoreCase = true) &&
                        !it.isChecked
                }
                if (existingIndex >= 0) {
                    val existing = updated[existingIndex]
                    updated[existingIndex] = existing.copy(amount = existing.amount + incoming.amount)
                } else {
                    updated.add(0, incoming)
                }
            }
            updated
        }
    }

    override suspend fun toggleShoppingItem(itemId: String) {
        shoppingFlow.update { list ->
            list.map { if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it }
        }
    }

    override suspend fun removeShoppingItem(itemId: String) {
        shoppingFlow.update { list -> list.filterNot { it.id == itemId } }
    }

    override suspend fun clearCheckedShoppingItems() {
        shoppingFlow.update { list -> list.filterNot { it.isChecked } }
    }

    override suspend fun updatePreferences(preferences: UserPreferences) {
        preferencesFlow.value = preferences
    }

    override suspend fun updateProfile(profile: UserProfile) {
        profileFlow.value = profile
    }

    override suspend fun saveRecipeNote(recipeId: String, noteText: String) {
        notesFlow.update { it + (recipeId to noteText.trim()) }
    }

    override suspend fun searchOnlineAndCache(query: String): Result<Int> = Result.success(0)

    override suspend fun fetchRandomOnlineRecipe(): Result<Recipe> =
        Result.success(recipesFlow.value.first())
}
