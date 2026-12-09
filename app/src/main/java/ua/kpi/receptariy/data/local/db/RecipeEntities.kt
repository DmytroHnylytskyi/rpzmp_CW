package ua.kpi.receptariy.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import ua.kpi.receptariy.data.model.CookingStep
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.ShoppingItem

/** Сутність таблиці кулінарних рецептів у локальній базі даних Room. */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: String,
    val cuisine: String,
    val difficulty: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val defaultServings: Int,
    val caloriesPerServing: Int,
    val proteinGrams: Int,
    val fatGrams: Int,
    val carbsGrams: Int,
    val imageUrl: String,
    val videoUrl: String,
    val sourceName: String,
    val sourceUrl: String,
    val isFavorite: Boolean,
    val isUserCreated: Boolean,
    val rating: Double,
    val dietaryTagsCsv: String,
    val updatedAtMs: Long
)

/** Дочірня сутність інгредієнта рецепта з каскадним видаленням. */
@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class IngredientEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val sortOrder: Int,
    val name: String,
    val amount: Double,
    val unit: String,
    val groupName: String,
    val isOptional: Boolean
)

/** Дочірня сутність кроку приготування рецепта з каскадним видаленням. */
@Entity(
    tableName = "recipe_steps",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class CookingStepEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val timerSeconds: Int,
    val tip: String
)

/** Сутність позиції списку покупок у локальній базі даних. */
@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val groupName: String,
    val recipeTitle: String,
    val isChecked: Boolean,
    val createdAtMs: Long
)

/** Сутність особистої нотатки користувача до рецепта. */
@Entity(
    tableName = "recipe_notes",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId", unique = true)]
)
data class RecipeNoteEntity(
    @PrimaryKey val recipeId: String,
    val noteText: String,
    val personalRating: Int,
    val updatedAtMs: Long
)

/** Реляційна проєкція рецепта разом із колекціями інгредієнтів та кроків. */
data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val ingredients: List<IngredientEntity>,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val steps: List<CookingStepEntity>
)

/** Перетворювач між сутностями Room та доменними моделями застосунку. */
object RecipeEntityMapper {

    fun toDomain(item: RecipeWithDetails): Recipe {
        val e = item.recipe
        val parsedTags = e.dietaryTagsCsv
            .split(",")
            .mapNotNull { token -> DietaryTag.entries.firstOrNull { it.name == token.trim() } }
            .toSet()

        return Recipe(
            id = e.id,
            title = e.title,
            subtitle = e.subtitle,
            description = e.description,
            category = RecipeCategory.entries.firstOrNull { it.name == e.category } ?: RecipeCategory.MAIN_COURSE,
            cuisine = e.cuisine,
            difficulty = DifficultyLevel.entries.firstOrNull { it.name == e.difficulty } ?: DifficultyLevel.MEDIUM,
            prepTimeMinutes = e.prepTimeMinutes,
            cookTimeMinutes = e.cookTimeMinutes,
            defaultServings = e.defaultServings,
            caloriesPerServing = e.caloriesPerServing,
            proteinGrams = e.proteinGrams,
            fatGrams = e.fatGrams,
            carbsGrams = e.carbsGrams,
            imageUrl = e.imageUrl,
            videoUrl = e.videoUrl,
            sourceName = e.sourceName,
            sourceUrl = e.sourceUrl,
            isFavorite = e.isFavorite,
            isUserCreated = e.isUserCreated,
            rating = e.rating,
            dietaryTags = parsedTags,
            ingredients = item.ingredients
                .sortedBy { it.sortOrder }
                .map { ing ->
                    Ingredient(
                        id = ing.id,
                        name = ing.name,
                        amount = ing.amount,
                        unit = ing.unit,
                        group = IngredientGroup.entries.firstOrNull { it.name == ing.groupName }
                            ?: IngredientGroup.OTHER,
                        isOptional = ing.isOptional
                    )
                },
            steps = item.steps
                .sortedBy { it.stepNumber }
                .map { st ->
                    CookingStep(
                        stepNumber = st.stepNumber,
                        title = st.title,
                        instruction = st.instruction,
                        timerSeconds = st.timerSeconds,
                        tip = st.tip
                    )
                }
        )
    }

    fun toEntities(
        recipe: Recipe,
        nowMs: Long = System.currentTimeMillis()
    ): Triple<RecipeEntity, List<IngredientEntity>, List<CookingStepEntity>> {
        val entity = RecipeEntity(
            id = recipe.id,
            title = recipe.title,
            subtitle = recipe.subtitle,
            description = recipe.description,
            category = recipe.category.name,
            cuisine = recipe.cuisine,
            difficulty = recipe.difficulty.name,
            prepTimeMinutes = recipe.prepTimeMinutes,
            cookTimeMinutes = recipe.cookTimeMinutes,
            defaultServings = recipe.defaultServings,
            caloriesPerServing = recipe.caloriesPerServing,
            proteinGrams = recipe.proteinGrams,
            fatGrams = recipe.fatGrams,
            carbsGrams = recipe.carbsGrams,
            imageUrl = recipe.imageUrl,
            videoUrl = recipe.videoUrl,
            sourceName = recipe.sourceName,
            sourceUrl = recipe.sourceUrl,
            isFavorite = recipe.isFavorite,
            isUserCreated = recipe.isUserCreated,
            rating = recipe.rating,
            dietaryTagsCsv = recipe.dietaryTags.joinToString(",") { it.name },
            updatedAtMs = nowMs
        )
        val ingEntities = recipe.ingredients.mapIndexed { idx, ing ->
            IngredientEntity(
                id = "${recipe.id}_ing_${idx}_${ing.id}",
                recipeId = recipe.id,
                sortOrder = idx,
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                groupName = ing.group.name,
                isOptional = ing.isOptional
            )
        }
        val stepEntities = recipe.steps.mapIndexed { idx, step ->
            CookingStepEntity(
                id = "${recipe.id}_step_${idx + 1}",
                recipeId = recipe.id,
                stepNumber = step.stepNumber,
                title = step.title,
                instruction = step.instruction,
                timerSeconds = step.timerSeconds,
                tip = step.tip
            )
        }
        return Triple(entity, ingEntities, stepEntities)
    }

    fun shoppingToDomain(entity: ShoppingItemEntity): ShoppingItem = ShoppingItem(
        id = entity.id,
        name = entity.name,
        amount = entity.amount,
        unit = entity.unit,
        group = IngredientGroup.entries.firstOrNull { it.name == entity.groupName } ?: IngredientGroup.OTHER,
        recipeTitle = entity.recipeTitle,
        isChecked = entity.isChecked
    )

    fun shoppingToEntity(
        item: ShoppingItem,
        createdAtMs: Long = System.currentTimeMillis()
    ): ShoppingItemEntity = ShoppingItemEntity(
        id = item.id,
        name = item.name,
        amount = item.amount,
        unit = item.unit,
        groupName = item.group.name,
        recipeTitle = item.recipeTitle,
        isChecked = item.isChecked,
        createdAtMs = createdAtMs
    )
}
