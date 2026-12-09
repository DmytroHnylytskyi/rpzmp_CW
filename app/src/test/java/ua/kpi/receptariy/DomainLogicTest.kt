package ua.kpi.receptariy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.data.SeedRecipeCatalog
import ua.kpi.receptariy.data.domain.PortionScaler
import ua.kpi.receptariy.data.domain.RecipeFilterEngine
import ua.kpi.receptariy.data.domain.RecipeValidator
import ua.kpi.receptariy.data.model.CookingTimer
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.RecipeFilterState
import ua.kpi.receptariy.data.model.RecipeSortOrder
import ua.kpi.receptariy.data.model.UserPreferences

/** Модульні тести доменної логіки масштабування порцій, фільтрації, таймера та валідації. */
class DomainLogicTest {

    private val catalog = SeedRecipeCatalog.initialRecipes()

    @Test
    fun portionScalerComputesProportionalAmounts() {
        assertEquals(600.0, PortionScaler.scaleAmount(300.0, 2, 4), 0.001)
        assertEquals(150.0, PortionScaler.scaleAmount(300.0, 2, 1), 0.001)
        assertEquals(0.0, PortionScaler.scaleAmount(100.0, 0, 2), 0.001)
    }

    @Test
    fun portionScalerFormatsIntegerAndDecimalValues() {
        assertEquals("250", PortionScaler.formatAmount(250.0))
        assertEquals("1,5", PortionScaler.formatAmount(1.5))
        assertEquals("0,25", PortionScaler.formatAmount(0.25))
        assertEquals("за смаком", PortionScaler.formatAmount(0.0))
    }

    @Test
    fun filterEngineMatchesQueryAndIngredients() {
        val byTitle = RecipeFilterEngine.apply(
            recipes = catalog,
            filter = RecipeFilterState(query = "борщ"),
            preferences = UserPreferences()
        )
        assertEquals(1, byTitle.size)
        assertEquals("rec-borsch", byTitle.first().id)

        val byIngredients = RecipeFilterEngine.apply(
            recipes = catalog,
            filter = RecipeFilterState(ingredientQuery = "борошно, ягоди"),
            preferences = UserPreferences()
        )
        assertEquals(1, byIngredients.size)
        assertEquals("rec-pancakes", byIngredients.first().id)
    }

    @Test
    fun filterEngineAppliesCategoryDietTimeAndSorting() {
        val filtered = RecipeFilterEngine.apply(
            recipes = catalog,
            filter = RecipeFilterState(
                dietaryTag = DietaryTag.VEGETARIAN,
                maxTimeMinutes = 30,
                sortOrder = RecipeSortOrder.TIME_ASC
            ),
            preferences = UserPreferences()
        )
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { DietaryTag.VEGETARIAN in it.dietaryTags && it.totalTimeMinutes <= 30 })
        for (i in 0 until filtered.lastIndex) {
            assertTrue(filtered[i].totalTimeMinutes <= filtered[i + 1].totalTimeMinutes)
        }
    }

    @Test
    fun filterEngineRespectsExcludedIngredientsPreference() {
        val prefs = UserPreferences(
            excludedIngredients = setOf("лосось"),
            hideExcludedByDefault = true
        )
        val result = RecipeFilterEngine.apply(catalog, RecipeFilterState(), prefs)
        assertTrue(result.none { it.id == "rec-salmon-baked" || it.id == "rec-salmon-salad" })
    }

    @Test
    fun filterEngineCountsActiveFiltersAccurately() {
        val state = RecipeFilterState(
            category = RecipeCategory.SOUP,
            onlyWithVideo = true,
            maxTimeMinutes = 60
        )
        assertEquals(3, state.activeFilterCount)
    }

    @Test
    fun cookingTimerFormatsMinutesAndHours() {
        val shortTimer = CookingTimer(id = "t1", label = "Паста", totalSeconds = 540, remainingSeconds = 125)
        assertEquals("02:05", shortTimer.formattedRemaining())

        val longTimer = CookingTimer(id = "t2", label = "Охолодження", totalSeconds = 7200, remainingSeconds = 3665)
        assertEquals("01:01:05", longTimer.formattedRemaining())
        assertEquals(3665f / 7200f, longTimer.progress, 0.001f)
    }

    @Test
    fun validatorRejectsInvalidDraftAndAcceptsValidDraft() {
        assertFalse(RecipeValidator.validateRecipeDraft("Аб", 2, 10, 10, 1, 1).isValid)
        assertFalse(RecipeValidator.validateRecipeDraft("Крем-суп", 0, 10, 10, 1, 1).isValid)
        assertFalse(RecipeValidator.validateRecipeDraft("Крем-суп", 2, 0, 0, 1, 1).isValid)
        assertFalse(RecipeValidator.validateRecipeDraft("Крем-суп", 2, 10, 10, 0, 1).isValid)
        assertFalse(RecipeValidator.validateRecipeDraft("Крем-суп", 2, 10, 10, 1, 0).isValid)
        assertTrue(RecipeValidator.validateRecipeDraft("Крем-суп гарбузовий", 4, 15, 25, 5, 3).isValid)
    }

    @Test
    fun validatorChecksTimerAndShoppingItem() {
        assertFalse(RecipeValidator.validateTimerInput("А", 5, 0).isValid)
        assertFalse(RecipeValidator.validateTimerInput("Бульйон", 0, 0).isValid)
        assertTrue(RecipeValidator.validateTimerInput("Бульйон", 30, 0).isValid)
        assertFalse(RecipeValidator.validateShoppingItem(" ").isValid)
        assertTrue(RecipeValidator.validateShoppingItem("Масло вершкове").isValid)
    }
}
