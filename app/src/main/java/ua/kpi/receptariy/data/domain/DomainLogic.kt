package ua.kpi.receptariy.data.domain

import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeFilterState
import ua.kpi.receptariy.data.model.RecipeSortOrder
import ua.kpi.receptariy.data.model.UserPreferences
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Результат перевірки коректності введених даних форми. */
data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

/** Модуль пропорційного перерахунку кількості інгредієнтів під задане число порцій. */
object PortionScaler {

    fun scaleAmount(
        baseAmount: Double,
        baseServings: Int,
        targetServings: Int
    ): Double {
        if (baseAmount <= 0.0 || baseServings <= 0 || targetServings <= 0) return 0.0
        val scaled = baseAmount * (targetServings.toDouble() / baseServings.toDouble())
        return (scaled * 100.0).roundToInt() / 100.0
    }

    fun scaleIngredients(
        ingredients: List<Ingredient>,
        baseServings: Int,
        targetServings: Int
    ): List<Ingredient> = ingredients.map { item ->
        item.copy(amount = scaleAmount(item.amount, baseServings, targetServings))
    }

    fun formatAmount(amount: Double): String {
        if (amount <= 0.0) return "за смаком"
        val roundedInt = amount.roundToInt().toDouble()
        if (abs(amount - roundedInt) < 0.01) {
            return roundedInt.toInt().toString()
        }
        val formatted = String.format(Locale.US, "%.2f", amount)
            .trimEnd('0')
            .trimEnd('.')
            .replace('.', ',')
        return formatted
    }
}

/** Модуль пошуку, багаторівневої фільтрації та сортування каталогу рецептів. */
object RecipeFilterEngine {

    fun apply(
        recipes: List<Recipe>,
        filter: RecipeFilterState,
        preferences: UserPreferences
    ): List<Recipe> {
        val textQuery = filter.query.trim().lowercase()
        val ingredientTokens = filter.ingredientQuery
            .split(",", ";")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        val excludedTokens = if (preferences.hideExcludedByDefault) {
            preferences.excludedIngredients.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }

        val filtered = recipes.filter { recipe ->
            val matchesQuery = textQuery.isEmpty() ||
                recipe.title.lowercase().contains(textQuery) ||
                recipe.subtitle.lowercase().contains(textQuery) ||
                recipe.description.lowercase().contains(textQuery) ||
                recipe.cuisine.lowercase().contains(textQuery) ||
                recipe.ingredients.any { it.name.lowercase().contains(textQuery) }

            val matchesIngredients = ingredientTokens.isEmpty() || ingredientTokens.all { token ->
                val stem = normalizeUkrainianStem(token)
                recipe.ingredients.any {
                    val lower = it.name.lowercase()
                    lower.contains(token) || lower.contains(stem)
                }
            }

            val matchesCategory = filter.category == null || recipe.category == filter.category
            val matchesCuisine = filter.cuisine == null ||
                recipe.cuisine.equals(filter.cuisine, ignoreCase = true)
            val matchesDifficulty = filter.difficulty == null || recipe.difficulty == filter.difficulty
            val matchesDiet = filter.dietaryTag == null || filter.dietaryTag in recipe.dietaryTags
            val matchesMaxTime = filter.maxTimeMinutes == null ||
                recipe.totalTimeMinutes <= filter.maxTimeMinutes
            val matchesUserCreated = !filter.onlyUserCreated || recipe.isUserCreated
            val matchesVideo = !filter.onlyWithVideo || recipe.hasVideo
            val matchesExclusions = excludedTokens.isEmpty() || excludedTokens.none { excluded ->
                val stem = normalizeUkrainianStem(excluded)
                recipe.ingredients.any {
                    val lower = it.name.lowercase()
                    lower.contains(excluded) || lower.contains(stem)
                }
            }

            matchesQuery &&
                matchesIngredients &&
                matchesCategory &&
                matchesCuisine &&
                matchesDifficulty &&
                matchesDiet &&
                matchesMaxTime &&
                matchesUserCreated &&
                matchesVideo &&
                matchesExclusions
        }

        return when (filter.sortOrder) {
            RecipeSortOrder.RATING_DESC -> filtered.sortedByDescending { it.rating }
            RecipeSortOrder.TIME_ASC -> filtered.sortedBy { it.totalTimeMinutes }
            RecipeSortOrder.TIME_DESC -> filtered.sortedByDescending { it.totalTimeMinutes }
            RecipeSortOrder.CALORIES_ASC -> filtered.sortedBy { it.caloriesPerServing }
            RecipeSortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    private fun normalizeUkrainianStem(token: String): String {
        if (token.length < 5) return token
        val endings = setOf('ь', 'а', 'я', 'у', 'ю', 'и', 'і', 'о', 'е')
        return if (token.last() in endings) token.dropLast(1) else token
    }
}

/** Модуль валідації форм створення рецепта, таймера та списку покупок. */
object RecipeValidator {

    fun validateRecipeDraft(
        title: String,
        servings: Int,
        prepMinutes: Int,
        cookMinutes: Int,
        ingredientsCount: Int,
        stepsCount: Int
    ): ValidationResult {
        if (title.trim().length < 3) {
            return ValidationResult(false, "Назва страви має містити щонайменше 3 символи")
        }
        if (servings !in 1..24) {
            return ValidationResult(false, "Кількість порцій має бути в межах від 1 до 24")
        }
        if (prepMinutes < 0 || cookMinutes < 0 || (prepMinutes + cookMinutes) <= 0) {
            return ValidationResult(false, "Загальний час приготування має перевищувати 0 хвилин")
        }
        if (ingredientsCount < 1) {
            return ValidationResult(false, "Додайте принаймні один інгредієнт")
        }
        if (stepsCount < 1) {
            return ValidationResult(false, "Додайте принаймні один крок приготування")
        }
        return ValidationResult(true)
    }

    fun validateTimerInput(label: String, minutes: Int, seconds: Int): ValidationResult {
        if (label.trim().length < 2) {
            return ValidationResult(false, "Вкажіть назву таймера (від 2 символів)")
        }
        val total = minutes * 60 + seconds
        if (total <= 0 || total > 12 * 3600) {
            return ValidationResult(false, "Тривалість таймера має бути від 1 с до 12 год")
        }
        return ValidationResult(true)
    }

    fun validateShoppingItem(name: String): ValidationResult {
        if (name.trim().length < 2) {
            return ValidationResult(false, "Вкажіть найменування продукту")
        }
        return ValidationResult(true)
    }
}
