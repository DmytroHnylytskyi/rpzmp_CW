package ua.kpi.receptariy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.MetaBadge
import ua.kpi.receptariy.ui.components.RecipeCoverImage
import ua.kpi.receptariy.ui.components.RecipeEditorialCard
import ua.kpi.receptariy.ui.components.SectionHeader
import ua.kpi.receptariy.ui.components.VectorIcon
import ua.kpi.receptariy.ui.viewmodel.ReceptariyUiState

/** Головний екран огляду каталогу, рекомендованих страв та категорій. */
@Composable
fun DiscoverScreen(
    state: ReceptariyUiState,
    onSelectCategory: (RecipeCategory?) -> Unit,
    onOpenRecipe: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenCreateRecipe: () -> Unit,
    onFetchRandomOnline: () -> Unit
) {
    val visibleRecipes = if (state.selectedDiscoverCategory == null) {
        state.allRecipes
    } else {
        state.allRecipes.filter { it.category == state.selectedDiscoverCategory }
    }
    val featured = state.allRecipes.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            OverviewMetricsRow(
                recipesCount = state.allRecipes.size,
                favoritesCount = state.favoriteRecipes.size,
                shoppingCount = state.uncheckedShoppingCount,
                onOpenShopping = onOpenShopping
            )
        }

        if (featured != null) {
            item {
                FeaturedRecipeBanner(
                    recipe = featured,
                    isLoading = state.isRemoteLoading,
                    onOpenRecipe = { onOpenRecipe(featured.id) },
                    onOpenSearch = onOpenSearch,
                    onFetchRandomOnline = onFetchRandomOnline
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Категорії страв",
                    actionLabel = "Новий рецепт",
                    onActionClick = onOpenCreateRecipe
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CategoryFilterChip(
                            label = "Усі",
                            selected = state.selectedDiscoverCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                    }
                    items(RecipeCategory.entries) { category ->
                        CategoryFilterChip(
                            label = category.title,
                            selected = state.selectedDiscoverCategory == category,
                            onClick = { onSelectCategory(category) }
                        )
                    }
                }
            }
        }

        if (state.quickRecipes.isNotEmpty() && state.selectedDiscoverCategory == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Швидко до 30 хвилин",
                        actionLabel = "Усі фільтри",
                        onActionClick = onOpenSearch
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.quickRecipes, key = { "quick-${it.id}" }) { recipe ->
                            QuickRecipeMiniCard(
                                recipe = recipe,
                                onClick = { onOpenRecipe(recipe.id) }
                            )
                        }
                    }
                }
            }
        }

        item {
            val feedTitle = state.selectedDiscoverCategory?.title ?: "Добірка рецептів"
            SectionHeader(
                title = "$feedTitle (${visibleRecipes.size})",
                actionLabel = if (state.selectedDiscoverCategory != null) "Скинути" else null,
                onActionClick = if (state.selectedDiscoverCategory != null) ({ onSelectCategory(null) }) else null
            )
        }

        if (visibleRecipes.isEmpty()) {
            item {
                EmptyStatePanel(
                    iconRes = R.drawable.ic_book,
                    title = "У вибраній категорії рецептів немає",
                    description = "Оберіть іншу категорію або додайте власний рецепт до колекції.",
                    actionLabel = "Показати всі страви",
                    onActionClick = { onSelectCategory(null) }
                )
            }
        } else {
            items(visibleRecipes, key = { it.id }) { recipe ->
                RecipeEditorialCard(
                    recipe = recipe,
                    onClick = { onOpenRecipe(recipe.id) },
                    onToggleFavorite = { onToggleFavorite(recipe.id) }
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricsRow(
    recipesCount: Int,
    favoritesCount: Int,
    shoppingCount: Int,
    onOpenShopping: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricTile(
            iconRes = R.drawable.ic_book,
            value = recipesCount.toString(),
            label = "У каталозі",
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            iconRes = R.drawable.ic_heart,
            value = favoritesCount.toString(),
            label = "В обраному",
            modifier = Modifier.weight(1f)
        )
        MetricTile(
            iconRes = R.drawable.ic_shopping_bag,
            value = shoppingCount.toString(),
            label = "Покупки",
            onClick = onOpenShopping,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricTile(
    iconRes: Int,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.let { base ->
            if (onClick != null) base.clickable(onClick = onClick) else base
        },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VectorIcon(
                resId = iconRes,
                contentDescription = label,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeaturedRecipeBanner(
    recipe: Recipe,
    isLoading: Boolean,
    onOpenRecipe: () -> Unit,
    onOpenSearch: () -> Unit,
    onFetchRandomOnline: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "РЕКОМЕНДАЦІЯ ДНЯ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = recipe.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetaBadge(R.drawable.ic_clock, "${recipe.totalTimeMinutes} хв")
                MetaBadge(R.drawable.ic_flame, "${recipe.caloriesPerServing} ккал")
                MetaBadge(R.drawable.ic_servings, "${recipe.defaultServings} порц.")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenRecipe,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Відкрити рецепт")
                }
                OutlinedButton(
                    onClick = onOpenSearch,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    VectorIcon(
                        resId = R.drawable.ic_search,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Пошук", color = MaterialTheme.colorScheme.onSurface)
                }
            }
            OutlinedButton(
                onClick = onFetchRandomOnline,
                enabled = !isLoading,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(16.dp).width(16.dp)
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
                Text(
                    text = if (isLoading) "Завантаження з TheMealDB..." else "Випадковий рецепт із TheMealDB API",
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surface,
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

@Composable
private fun QuickRecipeMiniCard(
    recipe: Recipe,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                RecipeCoverImage(
                    imageUrl = recipe.imageUrl,
                    contentDescription = recipe.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.medium)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetaBadge(R.drawable.ic_clock, "${recipe.totalTimeMinutes} хв")
                    MetaBadge(R.drawable.ic_flame, "${recipe.caloriesPerServing} ккал")
                }
            }
        }
    }
}
