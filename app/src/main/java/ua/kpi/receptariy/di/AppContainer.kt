package ua.kpi.receptariy.di

import android.content.Context
import ua.kpi.receptariy.data.OfflineFirstRecipeRepository
import ua.kpi.receptariy.data.RecipeRepository
import ua.kpi.receptariy.data.local.db.ReceptariyDatabase
import ua.kpi.receptariy.data.local.prefs.DataStoreUserSettingsStorage
import ua.kpi.receptariy.data.local.prefs.UserSettingsStorage
import ua.kpi.receptariy.data.notifications.TimerNotificationHelper
import ua.kpi.receptariy.data.notifications.TimerNotificationScheduler
import ua.kpi.receptariy.data.notifications.WorkManagerTimerScheduler
import ua.kpi.receptariy.data.remote.AndroidNetworkMonitor
import ua.kpi.receptariy.data.remote.NetworkAvailabilityProvider
import ua.kpi.receptariy.data.remote.RemoteMealDataSource
import ua.kpi.receptariy.data.remote.RetrofitMealDbDataSource
import ua.kpi.receptariy.data.remote.RetrofitServerApiClient
import ua.kpi.receptariy.data.remote.ServerApiClient
import ua.kpi.receptariy.data.remote.ServerSyncCoordinator
import ua.kpi.receptariy.data.remote.ServerSyncManager

/** Контейнер залежностей (Service Locator) клієнтської частини застосунку. */
class AppContainer private constructor(context: Context) {

    private val appContext = context.applicationContext

    val database: ReceptariyDatabase = ReceptariyDatabase.getInstance(appContext)
    val settingsStorage: UserSettingsStorage = DataStoreUserSettingsStorage(appContext)
    val networkMonitor: NetworkAvailabilityProvider = AndroidNetworkMonitor(appContext)
    val mealDbDataSource: RemoteMealDataSource = RetrofitMealDbDataSource.create()
    val serverApiClient: ServerApiClient = RetrofitServerApiClient()
    val timerScheduler: TimerNotificationScheduler = WorkManagerTimerScheduler(appContext)

    val recipeRepository: RecipeRepository = OfflineFirstRecipeRepository(
        recipeDao = database.recipeDao(),
        shoppingDao = database.shoppingDao(),
        noteDao = database.recipeNoteDao(),
        settingsStorage = settingsStorage,
        remoteDataSource = mealDbDataSource,
        networkProvider = networkMonitor
    )

    val syncCoordinator: ServerSyncCoordinator = ServerSyncManager(
        apiClient = serverApiClient,
        repository = recipeRepository,
        settingsStorage = settingsStorage
    )

    init {
        TimerNotificationHelper.ensureChannel(appContext)
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun get(context: Context): AppContainer =
            instance ?: synchronized(this) {
                instance ?: AppContainer(context).also { instance = it }
            }
    }
}
