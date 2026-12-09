package ua.kpi.receptariy

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.data.InMemoryRecipeRepository
import ua.kpi.receptariy.data.SeedRecipeCatalog
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.UserPreferences

/** Модульні тести реактивного репозиторію рецептів, списку покупок та налаштувань. */
class RecipeRepositoryTest {

    @Test
    fun toggleFavoriteUpdatesRecipeState() = runTest {
        val repo = InMemoryRecipeRepository()
        val targetId = "rec-carbonara"
        assertFalse(repo.observeRecipes().first().first { it.id == targetId }.isFavorite)

        repo.toggleFavorite(targetId)
        assertTrue(repo.observeRecipes().first().first { it.id == targetId }.isFavorite)
    }

    @Test
    fun upsertAndDeleteRecipeModifyCollection() = runTest {
        val repo = InMemoryRecipeRepository()
        val initialCount = repo.observeRecipes().first().size
        val custom = SeedRecipeCatalog.initialRecipes().first().copy(
            id = "user-custom-1",
            title = "Авторський овочевий рататуй",
            isUserCreated = true
        )

        repo.upsertRecipe(custom)
        assertEquals(initialCount + 1, repo.observeRecipes().first().size)

        repo.upsertRecipe(custom.copy(title = "Оновлений рататуй"))
        assertEquals(initialCount + 1, repo.observeRecipes().first().size)
        assertEquals("Оновлений рататуй", repo.observeRecipes().first().first { it.id == custom.id }.title)

        repo.deleteRecipe(custom.id)
        assertEquals(initialCount, repo.observeRecipes().first().size)
    }

    @Test
    fun shoppingListMergesDuplicateUnitsAndClearsChecked() = runTest {
        val repo = InMemoryRecipeRepository()
        val itemA = ShoppingItem("s-a", "Томати чері", 200.0, "г", IngredientGroup.PRODUCE)
        val itemB = ShoppingItem("s-b", "Томати чері", 150.0, "г", IngredientGroup.PRODUCE)

        repo.addShoppingItems(listOf(itemA, itemB))
        val merged = repo.observeShoppingList().first().first { it.name == "Томати чері" }
        assertEquals(350.0, merged.amount, 0.001)

        repo.toggleShoppingItem(merged.id)
        repo.clearCheckedShoppingItems()
        assertTrue(repo.observeShoppingList().first().none { it.name == "Томати чері" })
    }

    @Test
    fun updatePreferencesPersistsDietarySettings() = runTest {
        val repo = InMemoryRecipeRepository()
        val updated = UserPreferences(
            preferredDiet = DietaryTag.VEGAN,
            excludedIngredients = setOf("молоко", "мед"),
            hideExcludedByDefault = true
        )
        repo.updatePreferences(updated)
        assertEquals(updated, repo.observePreferences().first())
    }
}
