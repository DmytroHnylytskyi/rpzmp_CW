package ua.kpi.receptariy.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.domain.RecipeValidator
import ua.kpi.receptariy.data.model.CookingTimer
import ua.kpi.receptariy.data.model.TimerStatus
import ua.kpi.receptariy.data.notifications.TimerNotificationHelper
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.SectionHeader
import ua.kpi.receptariy.ui.components.TimerRingCanvas
import ua.kpi.receptariy.ui.components.VectorIcon

/** Екран керування паралельними кухонними таймерами з векторним індикатором прогресу. */
@Composable
fun TimersScreen(
    timers: List<CookingTimer>,
    onStartNewTimer: (label: String, durationSeconds: Int) -> Unit,
    onTogglePause: (String) -> Unit,
    onResetTimer: (String) -> Unit,
    onAddMinute: (String) -> Unit,
    onRemoveTimer: (String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("10") }
    var seconds by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(TimerNotificationHelper.canPostNotifications(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = granted || TimerNotificationHelper.canPostNotifications(context)
    }

    val presets = listOf(
        "Чай / заварювання" to 3 * 60,
        "Яйце всмятку" to 5 * 60,
        "Паста аль денте" to 9 * 60,
        "Запікання риби" to 15 * 60,
        "Тушкування овочів" to 25 * 60
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Сповіщення таймера вимкнено",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Надайте дозвіл для фонових сигналів WorkManager після завершення відліку.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Дозволити")
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Швидкі пресети")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { (title, duration) ->
                        OutlinedButton(
                            onClick = { onStartNewTimer(title, duration) },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            VectorIcon(R.drawable.ic_timer, null, size = 15.dp, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${duration / 60} хв · $title", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Новий кухонний таймер",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ReceptariyTextField(
                        value = label,
                        onValueChange = {
                            label = it
                            error = null
                        },
                        label = "Назва етапу",
                        placeholder = "Наприклад: Бульйон або запікання",
                        isError = error != null,
                        supportingText = error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReceptariyTextField(
                            value = minutes,
                            onValueChange = { minutes = it.filter(Char::isDigit) },
                            label = "Хвилини",
                            modifier = Modifier.weight(1f)
                        )
                        ReceptariyTextField(
                            value = seconds,
                            onValueChange = { seconds = it.filter(Char::isDigit) },
                            label = "Секунди",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val m = minutes.toIntOrNull() ?: 0
                            val s = seconds.toIntOrNull() ?: 0
                            val res = RecipeValidator.validateTimerInput(label, m, s)
                            if (!res.isValid) {
                                error = res.errorMessage
                                return@Button
                            }
                            onStartNewTimer(label, m * 60 + s)
                            label = ""
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VectorIcon(R.drawable.ic_play, null, size = 16.dp, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Запустити таймер")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Активні та збережені таймери (${timers.size})")
        }

        if (timers.isEmpty()) {
            item {
                EmptyStatePanel(
                    iconRes = R.drawable.ic_timer,
                    title = "Немає активних таймерів",
                    description = "Скористайтеся пресетами або запустіть таймер безпосередньо з кроку рецепта."
                )
            }
        } else {
            items(timers, key = { it.id }) { timer ->
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TimerRingCanvas(timer = timer, diameter = 96.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = timer.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Початково: ${timer.totalSeconds / 60} хв ${timer.totalSeconds % 60} с",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onTogglePause(timer.id) },
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    VectorIcon(
                                        resId = if (timer.status == TimerStatus.RUNNING) R.drawable.ic_pause else R.drawable.ic_play,
                                        contentDescription = null,
                                        size = 15.dp,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (timer.status == TimerStatus.RUNNING) "Пауза" else "Старт")
                                }
                                OutlinedButton(
                                    onClick = { onAddMinute(timer.id) },
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text("+1 хв", color = MaterialTheme.colorScheme.onSurface)
                                }
                                IconButton(onClick = { onResetTimer(timer.id) }) {
                                    VectorIcon(R.drawable.ic_refresh, "Скинути", size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onRemoveTimer(timer.id) }) {
                                    VectorIcon(R.drawable.ic_delete, "Видалити", size = 18.dp, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
