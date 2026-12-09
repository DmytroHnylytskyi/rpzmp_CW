package ua.kpi.receptariy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.RecipeSortOrder
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.RecipeCompactCard
import ua.kpi.receptariy.ui.components.VectorIcon
import ua.kpi.receptariy.ui.viewmodel.ReceptariyUiState

/** Екран пошуку рецептів за назвою, інгредієнтами та багаторівневими фільтрами. */
@Composable
fun SearchScreen(
    state: ReceptariyUiState,
    onQueryChange: (String) -> Unit,
    onIngredientQueryChange: (String) -> Unit,
    onCategoryChange: (RecipeCategory?) -> Unit,
    onCuisineChange: (String?) -> Unit,
    onDifficultyChange: (DifficultyLevel?) -> Unit,
    onDietChange: (DietaryTag?) -> Unit,
    onMaxTimeChange: (Int?) -> Unit,
    onOnlyVideoChange: (Boolean) -> Unit,
    onSortChange: (RecipeSortOrder) -> Unit,
    onResetFilters: () -> Unit,
    onSearchOnline: (String) -> Unit,
    onOpenRecipe: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val filter = state.filter

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ReceptariyTextField(
                value = filter.query,
                onValueChange = onQueryChange,
                label = "Пошук за назвою, кухнею або описом",
                placeholder = "Наприклад: борщ, pasta, salmon, curry",
                leadingIconRes = R.drawable.ic_search
            )
        }

        item {
            Button(
                onClick = { onSearchOnline(filter.query.ifBlank { "pasta" }) },
                enabled = !state.isRemoteLoading,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isRemoteLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    VectorIcon(
                        resId = R.drawable.ic_cloud_sync,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val labelQuery = filter.query.trim().ifBlank { "pasta" }
                Text(
                    text = if (state.isRemoteLoading) {
                        "Запит до TheMealDB API..."
                    } else {
                        "Завантажити онлайн із TheMealDB («$labelQuery»)"
                    }
                )
            }
        }

        item {
            ReceptariyTextField(
                value = filter.ingredientQuery,
                onValueChange = onIngredientQueryChange,
                label = "Інгредієнти в наявності (через кому)",
                placeholder = "Наприклад: сир, груша",
                leadingIconRes = R.drawable.ic_sliders
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { filtersExpanded = !filtersExpanded },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    VectorIcon(
                        resId = R.drawable.ic_filter,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val countLabel = if (filter.activeFilterCount > 0) " (${filter.activeFilterCount})" else ""
                    Text(
                        text = if (filtersExpanded) "Сховати фільтри$countLabel" else "Фільтри$countLabel",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (filter.activeFilterCount > 0 || filter.query.isNotBlank()) {
                    TextButton(onClick = onResetFilters) {
                        Text("Скинути все", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        if (filtersExpanded) {
            item {
                FilterControlsPanel(
                    state = state,
                    onCategoryChange = onCategoryChange,
                    onCuisineChange = onCuisineChange,
                    onDifficultyChange = onDifficultyChange,
                    onDietChange = onDietChange,
                    onMaxTimeChange = onMaxTimeChange,
                    onOnlyVideoChange = onOnlyVideoChange
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VectorIcon(
                        resId = R.drawable.ic_sort,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Сортування · знайдено: ${state.filteredRecipes.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RecipeSortOrder.entries) { order ->
                        SearchChip(
                            label = order.title,
                            selected = filter.sortOrder == order,
                            onClick = { onSortChange(order) }
                        )
                    }
                }
            }
        }

        if (state.filteredRecipes.isEmpty()) {
            item {
                EmptyStatePanel(
                    iconRes = R.drawable.ic_search,
                    title = "За заданими параметрами страв не знайдено",
                    description = "Змініть текст запиту або скиньте активні фільтри для відображення каталогу.",
                    actionLabel = "Скинути фільтри",
                    onActionClick = onResetFilters
                )
            }
        } else {
            items(state.filteredRecipes, key = { it.id }) { recipe ->
                RecipeCompactCard(
                    recipe = recipe,
                    onClick = { onOpenRecipe(recipe.id) },
                    onToggleFavorite = { onToggleFavorite(recipe.id) }
                )
            }
        }
    }
}

@Composable
private fun FilterControlsPanel(
    state: ReceptariyUiState,
    onCategoryChange: (RecipeCategory?) -> Unit,
    onCuisineChange: (String?) -> Unit,
    onDifficultyChange: (DifficultyLevel?) -> Unit,
    onDietChange: (DietaryTag?) -> Unit,
    onMaxTimeChange: (Int?) -> Unit,
    onOnlyVideoChange: (Boolean) -> Unit
) {
    val filter = state.filter
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Категорія", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SearchChip("Усі", filter.category == null) { onCategoryChange(null) }
                }
                items(RecipeCategory.entries) { item ->
                    SearchChip(item.title, filter.category == item) { onCategoryChange(item) }
                }
            }

            Text("Кухня", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SearchChip("Усі", filter.cuisine == null) { onCuisineChange(null) }
                }
                items(state.availableCuisines) { cuisine ->
                    SearchChip(cuisine, filter.cuisine == cuisine) { onCuisineChange(cuisine) }
                }
            }

            Text("Складність та час", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SearchChip("Будь-яка", filter.difficulty == null) { onDifficultyChange(null) }
                }
                items(DifficultyLevel.entries) { diff ->
                    SearchChip(diff.title, filter.difficulty == diff) { onDifficultyChange(diff) }
                }
                items(listOf(20, 30, 60)) { mins ->
                    SearchChip(
                        label = "До $mins хв",
                        selected = filter.maxTimeMinutes == mins,
                        onClick = { onMaxTimeChange(if (filter.maxTimeMinutes == mins) null else mins) }
                    )
                }
            }

            Text("Дієтичні параметри", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SearchChip("Без обмежень", filter.dietaryTag == null) { onDietChange(null) }
                }
                items(DietaryTag.entries) { tag ->
                    SearchChip(tag.title, filter.dietaryTag == tag) { onDietChange(tag) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Лише рецепти з відеоінструкцією",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = filter.onlyWithVideo,
                    onCheckedChange = onOnlyVideoChange
                )
            }
        }
    }
}

@Composable
private fun SearchChip(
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
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}
