package ua.kpi.receptariy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.domain.RecipeValidator
import ua.kpi.receptariy.data.model.CookingStep
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.VectorIcon
import java.util.UUID

/** Форма створення та редагування власного кулінарного рецепта з валідацією полів. */
@Composable
fun RecipeEditorScreen(
    existingRecipe: Recipe?,
    onBack: () -> Unit,
    onSave: (Recipe) -> Unit
) {
    var title by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.title ?: "") }
    var subtitle by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.subtitle ?: "") }
    var description by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.description ?: "") }
    var cuisine by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.cuisine ?: "Українська") }
    var category by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.category ?: RecipeCategory.MAIN_COURSE) }
    var difficulty by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.difficulty ?: DifficultyLevel.EASY) }
    var prepMinutes by remember(existingRecipe?.id) { mutableStateOf((existingRecipe?.prepTimeMinutes ?: 15).toString()) }
    var cookMinutes by remember(existingRecipe?.id) { mutableStateOf((existingRecipe?.cookTimeMinutes ?: 25).toString()) }
    var servings by remember(existingRecipe?.id) { mutableStateOf((existingRecipe?.defaultServings ?: 2).toString()) }
    var calories by remember(existingRecipe?.id) { mutableStateOf((existingRecipe?.caloriesPerServing ?: 350).toString()) }
    var videoUrl by remember(existingRecipe?.id) { mutableStateOf(existingRecipe?.videoUrl ?: "") }

    val ingredients = remember(existingRecipe?.id) {
        mutableStateListOf<Ingredient>().apply {
            if (existingRecipe != null) {
                addAll(existingRecipe.ingredients)
            }
        }
    }
    val steps = remember(existingRecipe?.id) {
        mutableStateListOf<CookingStep>().apply {
            if (existingRecipe != null) {
                addAll(existingRecipe.steps)
            }
        }
    }

    var newIngName by remember { mutableStateOf("") }
    var newIngAmount by remember { mutableStateOf("100") }
    var newIngUnit by remember { mutableStateOf("г") }

    var newStepTitle by remember { mutableStateOf("") }
    var newStepInstruction by remember { mutableStateOf("") }
    var newStepTimerMin by remember { mutableStateOf("0") }

    var validationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    VectorIcon(R.drawable.ic_back, null, size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Скасувати", color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = if (existingRecipe == null) "Новий рецепт" else "Редагування рецепта",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (validationError != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            ReceptariyTextField(
                value = title,
                onValueChange = { title = it },
                label = "Назва страви"
            )
        }
        item {
            ReceptariyTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = "Короткий підзаголовок"
            )
        }
        item {
            ReceptariyTextField(
                value = description,
                onValueChange = { description = it },
                label = "Опис страви",
                singleLine = false,
                minLines = 2
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Категорія", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RecipeCategory.entries) { item ->
                        EditorChip(item.title, category == item) { category = item }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Складність", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DifficultyLevel.entries.forEach { level ->
                        EditorChip(level.title, difficulty == level) { difficulty = level }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReceptariyTextField(
                    value = cuisine,
                    onValueChange = { cuisine = it },
                    label = "Кухня",
                    modifier = Modifier.weight(1f)
                )
                ReceptariyTextField(
                    value = servings,
                    onValueChange = { servings = it.filter(Char::isDigit) },
                    label = "Порцій",
                    modifier = Modifier.weight(0.6f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReceptariyTextField(
                    value = prepMinutes,
                    onValueChange = { prepMinutes = it.filter(Char::isDigit) },
                    label = "Підготовка, хв",
                    modifier = Modifier.weight(1f)
                )
                ReceptariyTextField(
                    value = cookMinutes,
                    onValueChange = { cookMinutes = it.filter(Char::isDigit) },
                    label = "Готування, хв",
                    modifier = Modifier.weight(1f)
                )
                ReceptariyTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit) },
                    label = "Ккал",
                    modifier = Modifier.weight(0.8f)
                )
            }
        }

        item {
            ReceptariyTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = "Посилання на відеорецепт (необов'язково)",
                leadingIconRes = R.drawable.ic_play_video
            )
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
                        text = "Інгредієнти (${ingredients.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ingredients.forEachIndexed { idx, ing ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ing.name} — ${ing.amount} ${ing.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { ingredients.removeAt(idx) }) {
                                VectorIcon(R.drawable.ic_delete, "Видалити", size = 18.dp, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    ReceptariyTextField(
                        value = newIngName,
                        onValueChange = { newIngName = it },
                        label = "Назва інгредієнта"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReceptariyTextField(
                            value = newIngAmount,
                            onValueChange = { newIngAmount = it },
                            label = "Кількість",
                            modifier = Modifier.weight(1f)
                        )
                        ReceptariyTextField(
                            value = newIngUnit,
                            onValueChange = { newIngUnit = it },
                            label = "Одиниця",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (newIngName.trim().length >= 2) {
                                val parsedAmount = newIngAmount.replace(",", ".").toDoubleOrNull() ?: 1.0
                                ingredients.add(
                                    Ingredient(
                                        id = "ing-${UUID.randomUUID()}",
                                        name = newIngName.trim(),
                                        amount = parsedAmount,
                                        unit = newIngUnit.trim().ifBlank { "г" },
                                        group = IngredientGroup.OTHER
                                    )
                                )
                                newIngName = ""
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VectorIcon(R.drawable.ic_plus, null, size = 16.dp, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Додати інгредієнт", color = MaterialTheme.colorScheme.onSurface)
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
                        text = "Кроки приготування (${steps.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${step.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = step.instruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { steps.removeAt(idx) }) {
                                VectorIcon(R.drawable.ic_delete, "Видалити", size = 18.dp, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    ReceptariyTextField(
                        value = newStepTitle,
                        onValueChange = { newStepTitle = it },
                        label = "Заголовок кроку"
                    )
                    ReceptariyTextField(
                        value = newStepInstruction,
                        onValueChange = { newStepInstruction = it },
                        label = "Інструкція виконання",
                        singleLine = false,
                        minLines = 2
                    )
                    ReceptariyTextField(
                        value = newStepTimerMin,
                        onValueChange = { newStepTimerMin = it.filter(Char::isDigit) },
                        label = "Таймер кроку, хв (0 — без таймера)"
                    )
                    OutlinedButton(
                        onClick = {
                            if (newStepInstruction.trim().length >= 3) {
                                val mins = newStepTimerMin.toIntOrNull() ?: 0
                                steps.add(
                                    CookingStep(
                                        stepNumber = steps.size + 1,
                                        title = newStepTitle.trim().ifBlank { "Етап ${steps.size + 1}" },
                                        instruction = newStepInstruction.trim(),
                                        timerSeconds = mins * 60
                                    )
                                )
                                newStepTitle = ""
                                newStepInstruction = ""
                                newStepTimerMin = "0"
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VectorIcon(R.drawable.ic_plus, null, size = 16.dp, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Додати крок", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val prep = prepMinutes.toIntOrNull() ?: 0
                    val cook = cookMinutes.toIntOrNull() ?: 0
                    val srv = servings.toIntOrNull() ?: 2
                    val kcal = calories.toIntOrNull() ?: 300
                    val result = RecipeValidator.validateRecipeDraft(
                        title = title,
                        servings = srv,
                        prepMinutes = prep,
                        cookMinutes = cook,
                        ingredientsCount = ingredients.size,
                        stepsCount = steps.size
                    )
                    if (!result.isValid) {
                        validationError = result.errorMessage
                        return@Button
                    }
                    validationError = null
                    val renumberedSteps = steps.mapIndexed { idx, step -> step.copy(stepNumber = idx + 1) }
                    val draft = Recipe(
                        id = existingRecipe?.id ?: "user-${UUID.randomUUID()}",
                        title = title.trim(),
                        subtitle = subtitle.trim().ifBlank { "Авторський рецепт користувача" },
                        description = description.trim().ifBlank { "Домашній рецепт із власної колекції." },
                        category = category,
                        cuisine = cuisine.trim().ifBlank { "Авторська" },
                        difficulty = difficulty,
                        prepTimeMinutes = prep,
                        cookTimeMinutes = cook,
                        defaultServings = srv,
                        caloriesPerServing = kcal,
                        proteinGrams = existingRecipe?.proteinGrams ?: 18,
                        fatGrams = existingRecipe?.fatGrams ?: 14,
                        carbsGrams = existingRecipe?.carbsGrams ?: 36,
                        imageUrl = existingRecipe?.imageUrl ?: "",
                        videoUrl = videoUrl.trim(),
                        sourceName = "Власна колекція",
                        isFavorite = existingRecipe?.isFavorite ?: true,
                        isUserCreated = true,
                        rating = existingRecipe?.rating ?: 5.0,
                        ingredients = ingredients.toList(),
                        steps = renumberedSteps
                    )
                    onSave(draft)
                    onBack()
                },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Зберегти рецепт")
            }
        }
    }
}

@Composable
private fun EditorChip(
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
