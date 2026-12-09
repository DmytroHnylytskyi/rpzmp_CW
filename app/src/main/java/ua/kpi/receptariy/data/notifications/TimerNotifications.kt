package ua.kpi.receptariy.data.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ua.kpi.receptariy.MainActivity
import ua.kpi.receptariy.R
import java.util.concurrent.TimeUnit

/** Підсистема локальних сповіщень про завершення кухонних таймерів. */
object TimerNotificationHelper {

    const val CHANNEL_ID = "receptariy_kitchen_timers"
    const val EXTRA_OPEN_TIMERS = "ua.kpi.receptariy.extra.OPEN_TIMERS"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Кухонні таймери",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Сповіщення про завершення етапів приготування страв"
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun showTimerFinished(context: Context, timerId: String, label: String) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TIMERS, true)
        }
        val notificationId = (timerId.hashCode() and 0x7FFFFFFF) % 100_000 + 100
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle("Таймер завершено")
            .setContentText("Етап «$label» готовий до наступної дії.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

/** Інтерфейс планування фонових сповіщень кухонного таймера. */
interface TimerNotificationScheduler {
    fun scheduleCompletion(timerId: String, label: String, delaySeconds: Int)
    fun cancelCompletion(timerId: String)
    fun notifyImmediately(timerId: String, label: String)
}

/** Фоновий працівник WorkManager для публікації сповіщення після завершення таймера. */
class TimerCompletionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val timerId = inputData.getString(KEY_TIMER_ID) ?: return Result.failure()
        val label = inputData.getString(KEY_TIMER_LABEL) ?: "Кухонний таймер"
        TimerNotificationHelper.showTimerFinished(applicationContext, timerId, label)
        return Result.success()
    }

    companion object {
        const val KEY_TIMER_ID = "timer_id"
        const val KEY_TIMER_LABEL = "timer_label"
    }
}

/** Реалізація планувальника таймерних сповіщень на основі Android WorkManager. */
class WorkManagerTimerScheduler(
    private val context: Context
) : TimerNotificationScheduler {

    override fun scheduleCompletion(timerId: String, label: String, delaySeconds: Int) {
        if (delaySeconds <= 0) return
        val input = Data.Builder()
            .putString(TimerCompletionWorker.KEY_TIMER_ID, timerId)
            .putString(TimerCompletionWorker.KEY_TIMER_LABEL, label)
            .build()
        val request = OneTimeWorkRequestBuilder<TimerCompletionWorker>()
            .setInitialDelay(delaySeconds.toLong(), TimeUnit.SECONDS)
            .setInputData(input)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(timerId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelCompletion(timerId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(timerId))
    }

    override fun notifyImmediately(timerId: String, label: String) {
        TimerNotificationHelper.showTimerFinished(context, timerId, label)
    }

    private fun workName(timerId: String): String = "receptariy_timer_$timerId"
}

/** Заглушка планувальника сповіщень для модульних тестів на JVM. */
object NoOpTimerScheduler : TimerNotificationScheduler {
    override fun scheduleCompletion(timerId: String, label: String, delaySeconds: Int) = Unit
    override fun cancelCompletion(timerId: String) = Unit
    override fun notifyImmediately(timerId: String, label: String) = Unit
}
