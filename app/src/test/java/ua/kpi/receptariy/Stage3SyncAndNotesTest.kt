package ua.kpi.receptariy

import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.data.InMemoryRecipeRepository
import ua.kpi.receptariy.data.SeedRecipeCatalog
import ua.kpi.receptariy.data.local.prefs.UserSettingsStorage
import ua.kpi.receptariy.data.model.SyncState
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile
import ua.kpi.receptariy.data.remote.MealDbItemDto
import ua.kpi.receptariy.data.remote.MealDbMapper
import ua.kpi.receptariy.data.remote.ServerApiClient
import ua.kpi.receptariy.data.remote.ServerAuthResponse
import ua.kpi.receptariy.data.remote.ServerHealthDto
import ua.kpi.receptariy.data.remote.ServerPreferencesDto
import ua.kpi.receptariy.data.remote.ServerRecipeDto
import ua.kpi.receptariy.data.remote.ServerShoppingItemDto
import ua.kpi.receptariy.data.remote.ServerSyncManager
import ua.kpi.receptariy.data.remote.ServerSyncMapper

/** Модульні тести клієнт-серверної синхронізації, мапера DTO та локалізації кухонь етапу 3. */
class Stage3SyncAndNotesTest {

    @Test
    fun serverSyncMapperRoundTripPreservesRecipeDetails() {
        val original = SeedRecipeCatalog.initialRecipes().first()
        val dto = ServerSyncMapper.recipeToDto(original)
        val restored = ServerSyncMapper.recipeFromDto(dto, isFavorite = true)

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.ingredients.size, restored.ingredients.size)
        assertEquals(original.steps.size, restored.steps.size)
        assertTrue(restored.isFavorite)
        assertTrue(restored.isUserCreated)
    }

    @Test
    fun serverSyncManagerRegisterAndSyncMergesRemoteRecipesAndFavorites() = runTest {
        val repo = InMemoryRecipeRepository()
        val settings = FakeSettingsStore()
        val sampleId = SeedRecipeCatalog.initialRecipes().first { !it.isFavorite }.id
        val fakeApi = FakeServerApiClient().apply {
            remoteRecipes.add(
                ServerSyncMapper.recipeToDto(
                    SeedRecipeCatalog.initialRecipes().first().copy(
                        id = "remote-user-recipe",
                        title = "Хмарний рецепт із сервера",
                        isUserCreated = true
                    )
                )
            )
            remoteFavorites.add(sampleId)
        }

        val manager = ServerSyncManager(fakeApi, repo, settings)
        val health = manager.checkHealth("http://127.0.0.1:8080/")
        assertTrue(health.isSuccess)
        assertTrue(health.getOrThrow().contains("SQLite"))

        val regResult = manager.register("http://127.0.0.1:8080", "Дмитро", "dmytro@kpi.ua", "Secret123")
        assertTrue(regResult.isSuccess)
        val summary = regResult.getOrThrow()
        assertTrue(summary.recipesSynced >= 1)
        assertTrue(summary.favoritesSynced >= 1)

        val recipes = repo.observeRecipes().first()
        assertTrue(recipes.any { it.id == "remote-user-recipe" })
        assertTrue(recipes.first { it.id == sampleId }.isFavorite)
        assertEquals("jwt-fake-token", settings.readAuthToken())
        assertEquals(SyncState.SYNCED, repo.observeProfile().first().syncState)
    }

    @Test
    fun serverSyncManagerMarksErrorStateOnServerFailure() = runTest {
        val repo = InMemoryRecipeRepository()
        val settings = FakeSettingsStore().apply { saveAuthToken("valid-token") }
        repo.updateProfile(
            UserProfile(
                id = "u1",
                displayName = "Тест",
                email = "t@kpi.ua",
                isAuthenticated = true,
                serverUrl = "http://127.0.0.1:8080/",
                syncState = SyncState.SYNCED
            )
        )
        val failingApi = FakeServerApiClient(failOnSync = true)
        val manager = ServerSyncManager(failingApi, repo, settings)

        val result = manager.syncNow()
        assertTrue(result.isFailure)
        assertEquals(SyncState.OFFLINE_ERROR, repo.observeProfile().first().syncState)
    }

    @Test
    fun serverSyncManagerLogoutResetsAuthAndToken() = runTest {
        val repo = InMemoryRecipeRepository()
        val settings = FakeSettingsStore().apply { saveAuthToken("jwt-token") }
        repo.updateProfile(
            UserProfile(
                id = "u1",
                displayName = "Дмитро",
                email = "dmytro@kpi.ua",
                isAuthenticated = true,
                syncState = SyncState.SYNCED
            )
        )
        val manager = ServerSyncManager(FakeServerApiClient(), repo, settings)
        manager.logout()

        assertNull(settings.readAuthToken())
        val profile = repo.observeProfile().first()
        assertFalse(profile.isAuthenticated)
        assertEquals(SyncState.LOCAL_ONLY, profile.syncState)
    }

    @Test
    fun mealDbMapperLocalizesAllWorldCuisinesToUkrainian() {
        val samples = mapOf(
            "Jamaican" to "Ямайська",
            "Filipino" to "Азійська",
            "France" to "Французька",
            "India" to "Індійська",
            "Kenyan" to "Африканська",
            "Uruguayan" to "Латиноамериканська",
            "UnknownRegion" to "Міжнародна"
        )
        val gson = Gson()
        samples.forEach { (raw, expected) ->
            val dto = gson.fromJson(
                """{"idMeal":"1","strMeal":"Dish","strArea":"$raw","strInstructions":"Cook for 10 min."}""",
                MealDbItemDto::class.java
            )
            val recipe = MealDbMapper.toDomain(dto)
            assertEquals("Кухня для $raw", expected, recipe.cuisine)
        }
    }

    private class FakeSettingsStore : UserSettingsStorage {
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

    private class FakeServerApiClient(
        private val failOnSync: Boolean = false
    ) : ServerApiClient {
        val remoteRecipes = mutableListOf<ServerRecipeDto>()
        val remoteFavorites = mutableListOf<String>()
        var savedPrefs: ServerPreferencesDto? = null
        var savedShopping: List<ServerShoppingItemDto> = emptyList()

        override suspend fun checkHealth(baseUrl: String): ServerHealthDto =
            ServerHealthDto("OK", "Receptariy Backend", "1.0.0", "SQLite (Exposed)", 1_000L)

        override suspend fun register(
            baseUrl: String,
            displayName: String,
            email: String,
            password: String
        ): ServerAuthResponse = ServerAuthResponse("jwt-fake-token", "u-1", displayName, email)

        override suspend fun login(baseUrl: String, email: String, password: String): ServerAuthResponse =
            ServerAuthResponse("jwt-fake-token", "u-1", "Дмитро", email)

        override suspend fun getRecipes(baseUrl: String, token: String): List<ServerRecipeDto> {
            if (failOnSync) throw IllegalStateException("Сервер недоступний")
            return remoteRecipes.toList()
        }

        override suspend fun upsertRecipe(baseUrl: String, token: String, recipe: ServerRecipeDto): ServerRecipeDto {
            if (failOnSync) throw IllegalStateException("Сервер недоступний")
            remoteRecipes.removeAll { it.id == recipe.id }
            remoteRecipes.add(recipe)
            return recipe
        }

        override suspend fun getFavorites(baseUrl: String, token: String): List<String> = remoteFavorites.toList()

        override suspend fun replaceFavorites(baseUrl: String, token: String, ids: List<String>): List<String> {
            remoteFavorites.clear()
            remoteFavorites.addAll(ids)
            return ids
        }

        override suspend fun getPreferences(baseUrl: String, token: String): ServerPreferencesDto =
            savedPrefs ?: ServerPreferencesDto()

        override suspend fun savePreferences(
            baseUrl: String,
            token: String,
            prefs: ServerPreferencesDto
        ): ServerPreferencesDto {
            savedPrefs = prefs
            return prefs
        }

        override suspend fun getShoppingList(baseUrl: String, token: String): List<ServerShoppingItemDto> =
            savedShopping

        override suspend fun replaceShoppingList(
            baseUrl: String,
            token: String,
            items: List<ServerShoppingItemDto>
        ): List<ServerShoppingItemDto> {
            savedShopping = items
            return items
        }
    }
}
