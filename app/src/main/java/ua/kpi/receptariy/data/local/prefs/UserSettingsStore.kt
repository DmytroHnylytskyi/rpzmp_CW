package ua.kpi.receptariy.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.SyncState
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile

private val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "receptariy_user_settings"
)

/** Контракт локального збереження вподобань, профілю та токена сесії. */
interface UserSettingsStorage {
    fun observePreferences(): Flow<UserPreferences>
    fun observeProfile(): Flow<UserProfile>
    suspend fun savePreferences(preferences: UserPreferences)
    suspend fun saveProfile(profile: UserProfile)
    suspend fun saveAuthToken(token: String?)
    suspend fun readAuthToken(): String?
}

/** Реалізація збереження налаштувань користувача на базі Jetpack Preferences DataStore. */
class DataStoreUserSettingsStorage(
    private val context: Context
) : UserSettingsStorage {

    override fun observePreferences(): Flow<UserPreferences> =
        context.userSettingsDataStore.data.map { prefs ->
            val dietName = prefs[KEY_PREFERRED_DIET]
            val diet = dietName?.let { name -> DietaryTag.entries.firstOrNull { it.name == name } }
            UserPreferences(
                preferredDiet = diet,
                excludedIngredients = prefs[KEY_EXCLUDED_INGREDIENTS] ?: emptySet(),
                favoriteCuisines = prefs[KEY_FAVORITE_CUISINES] ?: setOf("Українська", "Італійська"),
                defaultServings = prefs[KEY_DEFAULT_SERVINGS] ?: 2,
                timerNotificationsEnabled = prefs[KEY_TIMER_NOTIFICATIONS] ?: true,
                keepScreenOnWhileCooking = prefs[KEY_KEEP_SCREEN_ON] ?: true,
                hideExcludedByDefault = prefs[KEY_HIDE_EXCLUDED] ?: false
            )
        }

    override fun observeProfile(): Flow<UserProfile> =
        context.userSettingsDataStore.data.map { prefs ->
            val syncName = prefs[KEY_SYNC_STATE]
            val sync = SyncState.entries.firstOrNull { it.name == syncName } ?: SyncState.LOCAL_ONLY
            UserProfile(
                id = prefs[KEY_USER_ID] ?: "local-guest",
                displayName = prefs[KEY_DISPLAY_NAME] ?: "Локальний профіль",
                email = prefs[KEY_EMAIL] ?: "",
                isAuthenticated = prefs[KEY_AUTHENTICATED] ?: false,
                serverUrl = prefs[KEY_SERVER_URL] ?: "http://127.0.0.1:8080/",
                syncState = sync
            )
        }

    override suspend fun savePreferences(preferences: UserPreferences) {
        context.userSettingsDataStore.edit { prefs ->
            if (preferences.preferredDiet == null) {
                prefs.remove(KEY_PREFERRED_DIET)
            } else {
                prefs[KEY_PREFERRED_DIET] = preferences.preferredDiet.name
            }
            prefs[KEY_EXCLUDED_INGREDIENTS] = preferences.excludedIngredients
            prefs[KEY_FAVORITE_CUISINES] = preferences.favoriteCuisines
            prefs[KEY_DEFAULT_SERVINGS] = preferences.defaultServings
            prefs[KEY_TIMER_NOTIFICATIONS] = preferences.timerNotificationsEnabled
            prefs[KEY_KEEP_SCREEN_ON] = preferences.keepScreenOnWhileCooking
            prefs[KEY_HIDE_EXCLUDED] = preferences.hideExcludedByDefault
        }
    }

    override suspend fun saveProfile(profile: UserProfile) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[KEY_USER_ID] = profile.id
            prefs[KEY_DISPLAY_NAME] = profile.displayName
            prefs[KEY_EMAIL] = profile.email
            prefs[KEY_AUTHENTICATED] = profile.isAuthenticated
            prefs[KEY_SERVER_URL] = profile.serverUrl
            prefs[KEY_SYNC_STATE] = profile.syncState.name
        }
    }

    override suspend fun saveAuthToken(token: String?) {
        context.userSettingsDataStore.edit { prefs ->
            if (token.isNullOrBlank()) {
                prefs.remove(KEY_AUTH_TOKEN)
            } else {
                prefs[KEY_AUTH_TOKEN] = token
            }
        }
    }

    override suspend fun readAuthToken(): String? =
        context.userSettingsDataStore.data.first()[KEY_AUTH_TOKEN]

    private companion object {
        val KEY_PREFERRED_DIET = stringPreferencesKey("preferred_diet")
        val KEY_EXCLUDED_INGREDIENTS = stringSetPreferencesKey("excluded_ingredients")
        val KEY_FAVORITE_CUISINES = stringSetPreferencesKey("favorite_cuisines")
        val KEY_DEFAULT_SERVINGS = intPreferencesKey("default_servings")
        val KEY_TIMER_NOTIFICATIONS = booleanPreferencesKey("timer_notifications")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val KEY_HIDE_EXCLUDED = booleanPreferencesKey("hide_excluded")

        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        val KEY_EMAIL = stringPreferencesKey("user_email")
        val KEY_AUTHENTICATED = booleanPreferencesKey("user_authenticated")
        val KEY_SERVER_URL = stringPreferencesKey("server_url")
        val KEY_SYNC_STATE = stringPreferencesKey("sync_state")
        val KEY_AUTH_TOKEN = stringPreferencesKey("auth_token")
    }
}
