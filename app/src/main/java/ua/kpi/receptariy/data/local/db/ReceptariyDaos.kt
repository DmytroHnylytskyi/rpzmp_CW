package ua.kpi.receptariy.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Інтерфейс доступу до таблиць рецептів, інгредієнтів та кроків приготування. */
@Dao
interface RecipeDao {

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY isFavorite DESC, updatedAtMs DESC")
    fun observeAllWithDetails(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun findWithDetails(recipeId: String): RecipeWithDetails?

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun countRecipes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(recipe: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<CookingStepEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: String)

    @Query("DELETE FROM recipe_steps WHERE recipeId = :recipeId")
    suspend fun deleteStepsForRecipe(recipeId: String)

    @Transaction
    suspend fun upsertRecipeWithDetails(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<CookingStepEntity>
    ) {
        upsertRecipe(recipe)
        deleteIngredientsForRecipe(recipe.id)
        deleteStepsForRecipe(recipe.id)
        if (ingredients.isNotEmpty()) insertIngredients(ingredients)
        if (steps.isNotEmpty()) insertSteps(steps)
    }

    @Query("UPDATE recipes SET isFavorite = NOT isFavorite, updatedAtMs = :nowMs WHERE id = :recipeId")
    suspend fun toggleFavorite(recipeId: String, nowMs: Long)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: String)
}

/** Інтерфейс доступу до локальної таблиці списку покупок. */
@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, createdAtMs DESC")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE isChecked = 0")
    suspend fun getActiveOnce(): List<ShoppingItemEntity>

    @Query("SELECT COUNT(*) FROM shopping_items")
    suspend fun countItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ShoppingItemEntity>)

    @Query("UPDATE shopping_items SET isChecked = NOT isChecked WHERE id = :itemId")
    suspend fun toggleChecked(itemId: String)

    @Query("DELETE FROM shopping_items WHERE id = :itemId")
    suspend fun deleteById(itemId: String)

    @Query("DELETE FROM shopping_items WHERE isChecked = 1")
    suspend fun clearChecked()
}

/** Інтерфейс доступу до особистих нотаток користувача щодо рецептів. */
@Dao
interface RecipeNoteDao {

    @Query("SELECT * FROM recipe_notes")
    fun observeAll(): Flow<List<RecipeNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: RecipeNoteEntity)
}
