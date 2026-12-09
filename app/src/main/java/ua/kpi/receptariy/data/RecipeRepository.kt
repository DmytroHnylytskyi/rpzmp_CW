package ua.kpi.receptariy.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.data.model.UserPreferences
import ua.kpi.receptariy.data.model.UserProfile

/** Контракт доступу до даних каталогу рецептів, списку покупок і профілю користувача. */
interface RecipeRepository {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeShoppingList(): Flow<List<ShoppingItem>>
    fun observePreferences(): Flow<UserPreferences>
    fun observeProfile(): Flow<UserProfile>

    fun toggleFavorite(recipeId: String)
    fun upsertRecipe(recipe: Recipe)
    fun deleteRecipe(recipeId: String)
    fun addShoppingItems(items: List<ShoppingItem>)
    fun toggleShoppingItem(itemId: String)
    fun removeShoppingItem(itemId: String)
    fun clearCheckedShoppingItems()
    fun updatePreferences(preferences: UserPreferences)
    fun updateProfile(profile: UserProfile)
}

/** Локальна реактивна реалізація репозиторію для етапу моделювання та проєктування інтерфейсу. */
class InMemoryRecipeRepository(
    initialRecipes: List<Recipe> = SeedRecipeCatalog.initialRecipes()
) : RecipeRepository {

    private val recipesFlow = MutableStateFlow(initialRecipes)
    private val shoppingFlow = MutableStateFlow(SeedRecipeCatalog.initialShoppingList())
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    private val profileFlow = MutableStateFlow(UserProfile())

    override fun observeRecipes(): Flow<List<Recipe>> = recipesFlow.asStateFlow()
    override fun observeShoppingList(): Flow<List<ShoppingItem>> = shoppingFlow.asStateFlow()
    override fun observePreferences(): Flow<UserPreferences> = preferencesFlow.asStateFlow()
    override fun observeProfile(): Flow<UserProfile> = profileFlow.asStateFlow()

    override fun toggleFavorite(recipeId: String) {
        recipesFlow.update { list ->
            list.map { recipe ->
                if (recipe.id == recipeId) recipe.copy(isFavorite = !recipe.isFavorite) else recipe
            }
        }
    }

    override fun upsertRecipe(recipe: Recipe) {
        recipesFlow.update { list ->
            val exists = list.any { it.id == recipe.id }
            if (exists) {
                list.map { if (it.id == recipe.id) recipe else it }
            } else {
                listOf(recipe) + list
            }
        }
    }

    override fun deleteRecipe(recipeId: String) {
        recipesFlow.update { list -> list.filterNot { it.id == recipeId } }
    }

    override fun addShoppingItems(items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        shoppingFlow.update { current ->
            val updated = current.toMutableList()
            items.forEach { incoming ->
                val existingIndex = updated.indexOfFirst {
                    it.name.equals(incoming.name, ignoreCase = true) &&
                        it.unit.equals(incoming.unit, ignoreCase = true) &&
                        !it.isChecked
                }
                if (existingIndex >= 0) {
                    val existing = updated[existingIndex]
                    updated[existingIndex] = existing.copy(amount = existing.amount + incoming.amount)
                } else {
                    updated.add(0, incoming)
                }
            }
            updated
        }
    }

    override fun toggleShoppingItem(itemId: String) {
        shoppingFlow.update { list ->
            list.map { if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it }
        }
    }

    override fun removeShoppingItem(itemId: String) {
        shoppingFlow.update { list -> list.filterNot { it.id == itemId } }
    }

    override fun clearCheckedShoppingItems() {
        shoppingFlow.update { list -> list.filterNot { it.isChecked } }
    }

    override fun updatePreferences(preferences: UserPreferences) {
        preferencesFlow.value = preferences
    }

    override fun updateProfile(profile: UserProfile) {
        profileFlow.value = profile
    }
}
