package ua.kpi.receptariy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.RecipeCompactCard
import ua.kpi.receptariy.ui.components.VectorIcon
import ua.kpi.receptariy.ui.viewmodel.ReceptariyUiState
import ua.kpi.receptariy.ui.viewmodel.RecipeNoteItem

/** Екран особистої книги рецептів: обране, власні страви, нотатки та список покупок. */
@Composable
fun CookbookScreen(
    state: ReceptariyUiState,
    onOpenRecipe: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreateRecipe: () -> Unit,
    onOpenShoppingList: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Обране (${state.favoriteRecipes.size})",
        "Мої (${state.userRecipes.size})",
        "Нотатки (${state.notedRecipes.size})"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedTab),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateRecipe,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        VectorIcon(R.drawable.ic_plus, null, size = 16.dp, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Новий рецепт")
                    }
                    OutlinedButton(
                        onClick = onOpenShoppingList,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        VectorIcon(R.drawable.ic_shopping_bag, null, size = 16.dp, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Покупки (${state.uncheckedShoppingCount})", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (state.favoriteRecipes.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_heart,
                                title = "Список обраного порожній",
                                description = "Позначайте рецепти з каталогу або пошуку для швидкого доступу."
                            )
                        }
                    } else {
                        items(state.favoriteRecipes, key = { "fav-${it.id}" }) { recipe ->
                            RecipeCompactCard(
                                recipe = recipe,
                                onClick = { onOpenRecipe(recipe.id) },
                                onToggleFavorite = { onToggleFavorite(recipe.id) }
                            )
                        }
                    }
                }

                1 -> {
                    if (state.userRecipes.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_edit,
                                title = "Власні рецепти ще не додані",
                                description = "Створіть авторський рецепт із власними інгредієнтами, кроками та таймерами.",
                                actionLabel = "Створити рецепт",
                                onActionClick = onCreateRecipe
                            )
                        }
                    } else {
                        items(state.userRecipes, key = { "own-${it.id}" }) { recipe ->
                            RecipeCompactCard(
                                recipe = recipe,
                                onClick = { onOpenRecipe(recipe.id) },
                                onToggleFavorite = { onToggleFavorite(recipe.id) }
                            )
                        }
                    }
                }

                else -> {
                    if (state.notedRecipes.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_edit,
                                title = "Особистих нотаток ще немає",
                                description = "Відкрийте будь-яку страву та додайте примітку у блоці «Особиста нотатка (Room БД)»."
                            )
                        }
                    } else {
                        items(state.notedRecipes, key = { "note-${it.recipe.id}" }) { item ->
                            RecipeNoteSummaryCard(
                                item = item,
                                onClick = { onOpenRecipe(item.recipe.id) }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VectorIcon(R.drawable.ic_cloud_sync, null, size = 22.dp, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "Стан колекції: ${state.profile.syncState.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.lastSyncSummary
                                    ?: "Збережені рецепти, обране та нотатки доступні в локальній БД Room.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeNoteSummaryCard(
    item: RecipeNoteItem,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VectorIcon(R.drawable.ic_edit, null, size = 16.dp, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.recipe.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.recipe.category.title} · ${item.recipe.cuisine}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.noteText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
