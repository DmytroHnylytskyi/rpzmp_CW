package ua.kpi.receptariy.data.remote

import kotlinx.coroutines.flow.first
import ua.kpi.receptariy.data.RecipeRepository
import ua.kpi.receptariy.data.local.prefs.UserSettingsStorage
import ua.kpi.receptariy.data.model.SyncState
import ua.kpi.receptariy.data.model.UserProfile

/** Підсумок виконаної сесії клієнт-серверної синхронізації. */
data class SyncSummary(
    val recipesSynced: Int,
    val favoritesSynced: Int,
    val shoppingItemsSynced: Int
)

/** Контракт менеджера автентифікації та синхронізації клієнта із сервером Ktor. */
interface ServerSyncCoordinator {
    suspend fun checkHealth(serverUrl: String): Result<String>
    suspend fun register(serverUrl: String, displayName: String, email: String, password: String): Result<SyncSummary>
    suspend fun login(serverUrl: String, email: String, password: String): Result<SyncSummary>
    suspend fun logout()
    suspend fun syncNow(): Result<SyncSummary>
}

/** Реалізація двосторонньої синхронізації локального сховища із сервером Ktor. */
class ServerSyncManager(
    private val apiClient: ServerApiClient,
    private val repository: RecipeRepository,
    private val settingsStorage: UserSettingsStorage
) : ServerSyncCoordinator {

    override suspend fun checkHealth(serverUrl: String): Result<String> = runCatching {
        val health = apiClient.checkHealth(serverUrl)
        "Сервер активний: ${health.service} v${health.version} (${health.storageEngine})"
    }

    override suspend fun register(
        serverUrl: String,
        displayName: String,
        email: String,
        password: String
    ): Result<SyncSummary> = runCatching {
        val auth = apiClient.register(serverUrl, displayName.trim(), email.trim(), password)
        settingsStorage.saveAuthToken(auth.token)
        val profile = UserProfile(
            id = auth.userId,
            displayName = auth.displayName,
            email = auth.email,
            isAuthenticated = true,
            serverUrl = normalizeUrl(serverUrl),
            syncState = SyncState.SYNCING
        )
        repository.updateProfile(profile)
        performSync(profile, auth.token)
    }

    override suspend fun login(
        serverUrl: String,
        email: String,
        password: String
    ): Result<SyncSummary> = runCatching {
        val auth = apiClient.login(serverUrl, email.trim(), password)
        settingsStorage.saveAuthToken(auth.token)
        val profile = UserProfile(
            id = auth.userId,
            displayName = auth.displayName,
            email = auth.email,
            isAuthenticated = true,
            serverUrl = normalizeUrl(serverUrl),
            syncState = SyncState.SYNCING
        )
        repository.updateProfile(profile)
        performSync(profile, auth.token)
    }

    override suspend fun logout() {
        val current = repository.observeProfile().first()
        settingsStorage.saveAuthToken(null)
        repository.updateProfile(
            current.copy(
                id = "local-guest",
                email = "",
                isAuthenticated = false,
                syncState = SyncState.LOCAL_ONLY
            )
        )
    }

    override suspend fun syncNow(): Result<SyncSummary> = runCatching {
        val profile = repository.observeProfile().first()
        val token = settingsStorage.readAuthToken()
        if (!profile.isAuthenticated || token.isNullOrBlank()) {
            throw IllegalStateException("Увійдіть в обліковий запис для синхронізації із сервером")
        }
        repository.updateProfile(profile.copy(syncState = SyncState.SYNCING))
        try {
            performSync(profile, token)
        } catch (ex: Throwable) {
            repository.updateProfile(profile.copy(syncState = SyncState.OFFLINE_ERROR))
            throw ex
        }
    }

    private suspend fun performSync(profile: UserProfile, token: String): SyncSummary {
        val baseUrl = normalizeUrl(profile.serverUrl)

        val localRecipes = repository.observeRecipes().first()
        val localUserRecipes = localRecipes.filter { it.isUserCreated }
        localUserRecipes.forEach { recipe ->
            apiClient.upsertRecipe(baseUrl, token, ServerSyncMapper.recipeToDto(recipe))
        }

        val remoteRecipes = apiClient.getRecipes(baseUrl, token)
        val localById = localRecipes.associateBy { it.id }
        remoteRecipes.forEach { dto ->
            val existingFav = localById[dto.id]?.isFavorite ?: false
            repository.upsertRecipe(ServerSyncMapper.recipeFromDto(dto, isFavorite = existingFav))
        }

        val updatedRecipes = repository.observeRecipes().first()
        val localFavIds = updatedRecipes.filter { it.isFavorite }.map { it.id }.toSet()
        val remoteFavIds = apiClient.getFavorites(baseUrl, token).toSet()
        val mergedFavIds = (localFavIds + remoteFavIds).toList().sorted()
        mergedFavIds.forEach { favId ->
            if (favId !in localFavIds && updatedRecipes.any { it.id == favId }) {
                repository.toggleFavorite(favId)
            }
        }
        apiClient.replaceFavorites(baseUrl, token, mergedFavIds)

        val prefs = repository.observePreferences().first()
        apiClient.savePreferences(baseUrl, token, ServerSyncMapper.preferencesToDto(prefs))

        val shopping = repository.observeShoppingList().first()
        apiClient.replaceShoppingList(baseUrl, token, shopping.map(ServerSyncMapper::shoppingToDto))

        repository.updateProfile(profile.copy(syncState = SyncState.SYNCED))
        return SyncSummary(
            recipesSynced = maxOf(localUserRecipes.size, remoteRecipes.size),
            favoritesSynced = mergedFavIds.size,
            shoppingItemsSynced = shopping.size
        )
    }

    private fun normalizeUrl(raw: String): String {
        val cleaned = raw.trim().ifBlank { "http://127.0.0.1:8080/" }
        return if (cleaned.endsWith("/")) cleaned else "$cleaned/"
    }
}

/** Заглушка координатора синхронізації для модульних тестів без мережі. */
object NoOpServerSyncCoordinator : ServerSyncCoordinator {
    override suspend fun checkHealth(serverUrl: String): Result<String> =
        Result.failure(IllegalStateException("Сервер синхронізації не підключено"))

    override suspend fun register(
        serverUrl: String,
        displayName: String,
        email: String,
        password: String
    ): Result<SyncSummary> = Result.failure(IllegalStateException("Сервер синхронізації не підключено"))

    override suspend fun login(serverUrl: String, email: String, password: String): Result<SyncSummary> =
        Result.failure(IllegalStateException("Сервер синхронізації не підключено"))

    override suspend fun logout() = Unit

    override suspend fun syncNow(): Result<SyncSummary> =
        Result.failure(IllegalStateException("Сервер синхронізації не підключено"))
}
