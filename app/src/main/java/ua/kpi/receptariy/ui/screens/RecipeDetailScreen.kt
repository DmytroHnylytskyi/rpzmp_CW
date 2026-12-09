package ua.kpi.receptariy.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.domain.PortionScaler
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.MetaBadge
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.RecipeCoverImage
import ua.kpi.receptariy.ui.components.SectionHeader
import ua.kpi.receptariy.ui.components.VectorIcon
import java.util.Locale

/** Екран детального перегляду рецепта з масштабуванням порцій, відео та таймерами. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
    recipe: Recipe?,
    savedNote: String,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStartCookingMode: (Int) -> Unit,
    onAddIngredientsToShopping: (List<Ingredient>) -> Unit,
    onStartStepTimer: (label: String, seconds: Int) -> Unit,
    onSaveNote: (String) -> Unit,
    onEditRecipe: () -> Unit,
    onDeleteRecipe: () -> Unit
) {
    if (recipe == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStatePanel(
                iconRes = R.drawable.ic_book,
                title = "Рецепт не знайдено",
                description = "Запис міг бути видалений або переміщений.",
                actionLabel = "Повернутися",
                onActionClick = onBack
            )
        }
        return
    }

    val context = LocalContext.current
    var targetServings by rememberSaveable(recipe.id) { mutableIntStateOf(recipe.defaultServings) }
    var checkedIngredients by remember(recipe.id) { mutableStateOf(setOf<String>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val scaledIngredients = remember(recipe.ingredients, recipe.defaultServings, targetServings) {
        PortionScaler.scaleIngredients(recipe.ingredients, recipe.defaultServings, targetServings)
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Видалити рецепт?") },
            text = { Text("Рецепт «${recipe.title}» буде видалено з вашої колекції.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteRecipe()
                        onBack()
                    }
                ) {
                    Text("Видалити", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Скасувати")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
            ) {
                RecipeCoverImage(
                    imageUrl = recipe.imageUrl,
                    contentDescription = recipe.title,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconAction(
                        iconRes = R.drawable.ic_back,
                        contentDescription = "Назад",
                        onClick = onBack
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleIconAction(
                            iconRes = R.drawable.ic_share,
                            contentDescription = "Поділитися",
                            onClick = {
                                val summary = buildString {
                                    appendLine(recipe.title)
                                    appendLine("Порцій: $targetServings · Час: ${recipe.totalTimeMinutes} хв")
                                    appendLine()
                                    appendLine("Інгредієнти:")
                                    scaledIngredients.forEach { ing ->
                                        appendLine("- ${ing.name}: ${PortionScaler.formatAmount(ing.amount)} ${ing.unit}")
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, recipe.title)
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, "Поділитися рецептом")) }
                            }
                        )
                        if (recipe.isUserCreated) {
                            CircleIconAction(
                                iconRes = R.drawable.ic_edit,
                                contentDescription = "Редагувати",
                                onClick = onEditRecipe
                            )
                            CircleIconAction(
                                iconRes = R.drawable.ic_delete,
                                contentDescription = "Видалити",
                                onClick = { showDeleteDialog = true }
                            )
                        }
                        CircleIconAction(
                            iconRes = if (recipe.isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                            contentDescription = "Обране",
                            tint = if (recipe.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            onClick = onToggleFavorite
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${recipe.category.title} · ${recipe.cuisine} · ${recipe.difficulty.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = recipe.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    MetaBadge(R.drawable.ic_clock, "Усього ${recipe.totalTimeMinutes} хв")
                    MetaBadge(R.drawable.ic_flame, "${recipe.caloriesPerServing} ккал")
                    MetaBadge(
                        iconRes = R.drawable.ic_star,
                        text = String.format(Locale.US, "%.1f", recipe.rating),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                if (recipe.dietaryTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recipe.dietaryTags.forEach { tag ->
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = tag.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            NutritionPanel(
                recipe = recipe,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (recipe.hasVideo) {
            item {
                VideoGuideCard(
                    recipe = recipe,
                    onOpenVideo = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(recipe.videoUrl)))
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Інгредієнти",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    PortionStepper(
                        servings = targetServings,
                        onDecrease = { if (targetServings > 1) targetServings -= 1 },
                        onIncrease = { if (targetServings < 24) targetServings += 1 }
                    )
                }

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        scaledIngredients.forEachIndexed { index, ing ->
                            val isHave = ing.id in checkedIngredients
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        checkedIngredients = if (isHave) {
                                            checkedIngredients - ing.id
                                        } else {
                                            checkedIngredients + ing.id
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isHave,
                                    onCheckedChange = {
                                        checkedIngredients = if (it) {
                                            checkedIngredients + ing.id
                                        } else {
                                            checkedIngredients - ing.id
                                        }
                                    }
                                )
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isHave) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textDecoration = if (isHave) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${PortionScaler.formatAmount(ing.amount)} ${ing.unit}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (index < scaledIngredients.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                val missing = scaledIngredients.filterNot { it.id in checkedIngredients }
                OutlinedButton(
                    onClick = { onAddIngredientsToShopping(missing.ifEmpty { scaledIngredients }) },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VectorIcon(
                        resId = R.drawable.ic_shopping_bag,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (missing.size < scaledIngredients.size && missing.isNotEmpty()) {
                            "Додати відсутні до списку покупок (${missing.size})"
                        } else {
                            "Додати інгредієнти до списку покупок"
                        },
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Етапи приготування (${recipe.steps.size})",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        items(recipe.steps, key = { "${recipe.id}-step-${it.stepNumber}" }) { step ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (step.title.startsWith("Етап ")) {
                                "Крок ${step.stepNumber}"
                            } else {
                                "Крок ${step.stepNumber}. ${step.title}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        if (step.timerSeconds > 0) {
                            TextButton(
                                onClick = {
                                    onStartStepTimer("${recipe.title}: ${step.title}", step.timerSeconds)
                                }
                            ) {
                                VectorIcon(
                                    resId = R.drawable.ic_timer,
                                    contentDescription = null,
                                    size = 15.dp,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${step.timerSeconds / 60} хв",
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    Text(
                        text = step.instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (step.tip.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Порада: ${step.tip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            var noteDraft by remember(recipe.id, savedNote) { mutableStateOf(savedNote) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Особиста нотатка (Room БД)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ReceptariyTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = "Коментар до рецепта або корекція пропорцій",
                        singleLine = false,
                        minLines = 2
                    )
                    OutlinedButton(
                        onClick = { onSaveNote(noteDraft) },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VectorIcon(R.drawable.ic_check, null, size = 16.dp, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Зберегти нотатку", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item {
            Button(
                onClick = { onStartCookingMode(targetServings) },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
            ) {
                VectorIcon(
                    resId = R.drawable.ic_play,
                    contentDescription = null,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Розпочати покрокове приготування")
            }
        }
    }
}

@Composable
private fun CircleIconAction(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
            VectorIcon(iconRes, contentDescription, size = 19.dp, tint = tint)
        }
    }
}

@Composable
private fun NutritionPanel(
    recipe: Recipe,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NutritionCell("Енергія", "${recipe.caloriesPerServing} ккал")
            NutritionCell("Білки", "${recipe.proteinGrams} г")
            NutritionCell("Жири", "${recipe.fatGrams} г")
            NutritionCell("Вуглеводи", "${recipe.carbsGrams} г")
        }
    }
}

@Composable
private fun NutritionCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VideoGuideCard(
    recipe: Recipe,
    onOpenVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenVideo),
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
            VectorIcon(
                resId = R.drawable.ic_play_video,
                contentDescription = "Відеорецепт",
                size = 28.dp,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Відеоінструкція приготування",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Джерело: ${recipe.sourceName} · відкрити відео",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            VectorIcon(
                resId = R.drawable.ic_external_link,
                contentDescription = null,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PortionStepper(
    servings: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrease, modifier = Modifier.size(34.dp)) {
                VectorIcon(R.drawable.ic_minus, "Зменшити порції", size = 16.dp, tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = "$servings порц.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(onClick = onIncrease, modifier = Modifier.size(34.dp)) {
                VectorIcon(R.drawable.ic_plus, "Збільшити порції", size = 16.dp, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
