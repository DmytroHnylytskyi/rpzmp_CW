package ua.kpi.receptariy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.VectorIcon
import ua.kpi.receptariy.ui.viewmodel.ReceptariyUiState

/** Екран профілю користувача, дієтичних уподобань та параметрів серверної синхронізації. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: ReceptariyUiState,
    onUpdatePreferences: (UserPreferences) -> Unit,
    onUpdateProfile: (UserProfile) -> Unit,
    onOpenShoppingList: () -> Unit
) {
    val prefs = state.preferences
    val profile = state.profile
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var serverUrl by remember(profile.serverUrl) { mutableStateOf(profile.serverUrl) }
    var excludedInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VectorIcon(R.drawable.ic_profile, null, size = 28.dp, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Стан підключення: ${profile.syncState.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    ReceptariyTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Ім'я користувача"
                    )
                    ReceptariyTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = "Адреса сервера синхронізації",
                        leadingIconRes = R.drawable.ic_cloud_sync
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onUpdateProfile(
                                    profile.copy(
                                        displayName = displayName.trim().ifBlank { "Локальний профіль" },
                                        serverUrl = serverUrl.trim().ifBlank { "http://127.0.0.1:8080/" }
                                    )
                                )
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Зберегти профіль")
                        }
                        OutlinedButton(
                            onClick = onOpenShoppingList,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Покупки (${state.uncheckedShoppingCount})", color = MaterialTheme.colorScheme.onSurface)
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
                        text = "Дієтичні вподобання",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProfileChoiceChip(
                            label = "Без обмежень",
                            selected = prefs.preferredDiet == null,
                            onClick = { onUpdatePreferences(prefs.copy(preferredDiet = null)) }
                        )
                        DietaryTag.entries.forEach { tag ->
                            ProfileChoiceChip(
                                label = tag.title,
                                selected = prefs.preferredDiet == tag,
                                onClick = { onUpdatePreferences(prefs.copy(preferredDiet = tag)) }
                            )
                        }
                    }

                    Text(
                        text = "Улюблені кухні світу",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.availableCuisines.forEach { cuisine ->
                            val selected = cuisine in prefs.favoriteCuisines
                            ProfileChoiceChip(
                                label = cuisine,
                                selected = selected,
                                onClick = {
                                    val next = if (selected) prefs.favoriteCuisines - cuisine else prefs.favoriteCuisines + cuisine
                                    onUpdatePreferences(prefs.copy(favoriteCuisines = next))
                                }
                            )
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
                        text = "Виключені інгредієнти та алергени",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReceptariyTextField(
                            value = excludedInput,
                            onValueChange = { excludedInput = it },
                            label = "Додати обмеження",
                            placeholder = "Наприклад: арахіс, молоко",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = excludedInput.trim()
                                if (cleaned.length >= 2) {
                                    onUpdatePreferences(
                                        prefs.copy(excludedIngredients = prefs.excludedIngredients + cleaned)
                                    )
                                    excludedInput = ""
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            VectorIcon(R.drawable.ic_plus, "Додати", size = 18.dp, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    if (prefs.excludedIngredients.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prefs.excludedIngredients.forEach { item ->
                                Surface(
                                    onClick = {
                                        onUpdatePreferences(
                                            prefs.copy(excludedIngredients = prefs.excludedIngredients - item)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        VectorIcon(
                                            resId = R.drawable.ic_close,
                                            contentDescription = "Прибрати",
                                            size = 14.dp,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    PreferenceSwitchRow(
                        title = "Приховувати рецепти з виключеними інгредієнтами",
                        checked = prefs.hideExcludedByDefault,
                        onCheckedChange = { onUpdatePreferences(prefs.copy(hideExcludedByDefault = it)) }
                    )
                    PreferenceSwitchRow(
                        title = "Сповіщення після завершення таймера",
                        checked = prefs.timerNotificationsEnabled,
                        onCheckedChange = { onUpdatePreferences(prefs.copy(timerNotificationsEnabled = it)) }
                    )
                    PreferenceSwitchRow(
                        title = "Підтримувати екран активним під час приготування",
                        checked = prefs.keepScreenOnWhileCooking,
                        onCheckedChange = { onUpdatePreferences(prefs.copy(keepScreenOnWhileCooking = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
