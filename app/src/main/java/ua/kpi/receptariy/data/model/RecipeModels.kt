package ua.kpi.receptariy.data.model

/** Категорія кулінарної страви. */
enum class RecipeCategory(val title: String) {
    BREAKFAST("Сніданки"),
    SOUP("Перші страви"),
    MAIN_COURSE("Основні страви"),
    PASTA("Паста та крупи"),
    SALAD("Салати"),
    DESSERT("Десерти"),
    DRINK("Напої")
}

/** Рівень складності приготування рецепта. */
enum class DifficultyLevel(val title: String) {
    EASY("Легкий"),
    MEDIUM("Середній"),
    HARD("Складний")
}

/** Дієтична або функціональна ознака страви. */
enum class DietaryTag(val title: String) {
    VEGETARIAN("Вегетаріанська"),
    VEGAN("Веганська"),
    GLUTEN_FREE("Без глютену"),
    DAIRY_FREE("Без лактози"),
    HIGH_PROTEIN("Високобілкова"),
    QUICK_MEAL("До 30 хв")
}

/** Група інгредієнтів для структуризації списку покупок. */
enum class IngredientGroup(val title: String) {
    PRODUCE("Овочі та зелень"),
    MEAT_FISH("М'ясо та риба"),
    DAIRY("Молочні продукти"),
    GROCERY("Бакалія та крупи"),
    SPICES("Спеції та соуси"),
    FRUITS("Фрукти та ягоди"),
    OTHER("Інше")
}

/** Модель окремого інгредієнта у складі рецепта. */
data class Ingredient(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val group: IngredientGroup = IngredientGroup.OTHER,
    val isOptional: Boolean = false
)

/** Модель кроку покрокового приготування страви. */
data class CookingStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val timerSeconds: Int = 0,
    val tip: String = ""
)

/** Основна доменна модель кулінарного рецепта. */
data class Recipe(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: RecipeCategory,
    val cuisine: String,
    val difficulty: DifficultyLevel,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val defaultServings: Int,
    val caloriesPerServing: Int,
    val proteinGrams: Int,
    val fatGrams: Int,
    val carbsGrams: Int,
    val imageUrl: String = "",
    val videoUrl: String = "",
    val sourceName: String = "Рецептарій",
    val sourceUrl: String = "",
    val isFavorite: Boolean = false,
    val isUserCreated: Boolean = false,
    val rating: Double = 4.7,
    val dietaryTags: Set<DietaryTag> = emptySet(),
    val ingredients: List<Ingredient>,
    val steps: List<CookingStep>
) {
    val totalTimeMinutes: Int
        get() = prepTimeMinutes + cookTimeMinutes

    val hasVideo: Boolean
        get() = videoUrl.isNotBlank()
}
