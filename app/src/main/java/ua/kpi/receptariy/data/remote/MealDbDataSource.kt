package ua.kpi.receptariy.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ua.kpi.receptariy.data.model.CookingStep
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import java.util.concurrent.TimeUnit

/** Перетворювач DTO зовнішнього API TheMealDB у доменну модель рецепта. */
object MealDbMapper {

    private val numberRegex = Regex("^(\\d+(?:[.,]\\d+)?)\\s*(.*)$")
    private val minuteRegex = Regex("(\\d{1,3})\\s*(?:min|mins|minute|minutes|хв)", RegexOption.IGNORE_CASE)

    fun toDomain(dto: MealDbItemDto, existingFavorite: Boolean = false): Recipe {
        val mealId = dto.idMeal?.trim().orEmpty().ifBlank { "unknown" }
        val title = dto.strMeal?.trim().orEmpty().ifBlank { "Рецепт із каталогу" }
        val category = mapCategory(dto.strCategory)
        val cuisine = mapCuisine(dto.strArea)
        val ingredients = dto.rawIngredientPairs().mapIndexed { index, (name, rawMeasure) ->
            val (amount, unit) = parseMeasure(rawMeasure)
            Ingredient(
                id = "mealdb_${mealId}_ing_$index",
                name = name,
                amount = amount,
                unit = unit,
                group = inferGroup(name)
            )
        }
        val steps = parseInstructions(dto.strInstructions.orEmpty())
        val totalTimerMinutes = steps.sumOf { it.timerSeconds } / 60
        val cookMinutes = totalTimerMinutes.coerceIn(15, 75)
        val prepMinutes = (ingredients.size * 2).coerceIn(10, 25)
        val tags = inferDietaryTags(dto.strCategory, dto.strTags, prepMinutes + cookMinutes)

        return Recipe(
            id = "mealdb-$mealId",
            title = title,
            subtitle = "$cuisine кухня · зовнішній каталог TheMealDB",
            description = steps.firstOrNull()?.instruction?.take(180)
                ?: "Рецепт отримано із зовнішнього онлайн-каталогу TheMealDB.",
            category = category,
            cuisine = cuisine,
            difficulty = when {
                ingredients.size <= 6 -> DifficultyLevel.EASY
                ingredients.size <= 12 -> DifficultyLevel.MEDIUM
                else -> DifficultyLevel.HARD
            },
            prepTimeMinutes = prepMinutes,
            cookTimeMinutes = cookMinutes,
            defaultServings = 2,
            caloriesPerServing = (260 + ingredients.size * 22).coerceIn(220, 680),
            proteinGrams = (12 + ingredients.size).coerceIn(8, 38),
            fatGrams = (10 + ingredients.size).coerceIn(6, 30),
            carbsGrams = (24 + ingredients.size * 2).coerceIn(14, 65),
            imageUrl = dto.strMealThumb?.trim().orEmpty(),
            videoUrl = dto.strYoutube?.trim().orEmpty(),
            sourceName = "TheMealDB",
            sourceUrl = dto.strSource?.trim().orEmpty().ifBlank { "https://www.themealdb.com/meal/$mealId" },
            isFavorite = existingFavorite,
            isUserCreated = false,
            rating = 4.6,
            dietaryTags = tags,
            ingredients = ingredients,
            steps = steps
        )
    }

    fun parseMeasure(rawMeasure: String): Pair<Double, String> {
        val cleaned = rawMeasure.trim()
        if (cleaned.isEmpty()) return 0.0 to ""
        if (cleaned.startsWith("1/2")) return 0.5 to cleaned.removePrefix("1/2").trim()
        if (cleaned.startsWith("1/4")) return 0.25 to cleaned.removePrefix("1/4").trim()
        if (cleaned.startsWith("3/4")) return 0.75 to cleaned.removePrefix("3/4").trim()
        val match = numberRegex.find(cleaned)
        if (match != null) {
            val amount = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
            val unit = match.groupValues[2].trim().ifBlank { "шт" }
            return amount to unit
        }
        return 1.0 to cleaned
    }

    private fun parseInstructions(raw: String): List<CookingStep> {
        val chunks = raw
            .replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.length > 8 }

        val normalized = if (chunks.size >= 2) {
            chunks
        } else {
            raw.split(Regex("(?<=[.!?])\\s+"))
                .map { it.trim() }
                .filter { it.length > 10 }
                .chunked(2)
                .map { it.joinToString(" ") }
        }

        if (normalized.isEmpty()) {
            return listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Основне приготування",
                    instruction = "Підготуйте зазначені інгредієнти та виконайте термічну обробку до готовності.",
                    timerSeconds = 900
                )
            )
        }

        return normalized.take(10).mapIndexed { index, text ->
            val detectedMin = minuteRegex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            CookingStep(
                stepNumber = index + 1,
                title = "Етап ${index + 1}",
                instruction = text,
                timerSeconds = if (detectedMin in 1..180) detectedMin * 60 else 0
            )
        }
    }

    private fun mapCategory(raw: String?): RecipeCategory = when (raw?.trim()?.lowercase()) {
        "breakfast" -> RecipeCategory.BREAKFAST
        "pasta" -> RecipeCategory.PASTA
        "dessert" -> RecipeCategory.DESSERT
        "starter", "side" -> RecipeCategory.SALAD
        "vegetarian", "vegan" -> RecipeCategory.MAIN_COURSE
        else -> RecipeCategory.MAIN_COURSE
    }

    private fun mapCuisine(raw: String?): String = when (raw?.trim()?.lowercase()) {
        "ukrainian" -> "Українська"
        "italian" -> "Італійська"
        "french", "france" -> "Французька"
        "greek" -> "Грецька"
        "japanese" -> "Японська"
        "chinese", "thai", "vietnamese", "malaysian", "filipino" -> "Азійська"
        "american" -> "Американська"
        "canadian" -> "Канадська"
        "british", "irish" -> "Британська"
        "mexican" -> "Мексиканська"
        "jamaican" -> "Ямайська"
        "uruguayan", "argentinian", "brazilian" -> "Латиноамериканська"
        "spanish", "portuguese" -> "Іспанська"
        "indian", "india" -> "Індійська"
        "polish", "croatian", "dutch", "norwegian", "russian" -> "Європейська"
        "turkish", "egyptian", "moroccan", "tunisian", "syrian" -> "Близькосхідна"
        "kenyan" -> "Африканська"
        else -> "Міжнародна"
    }

    private fun inferDietaryTags(category: String?, tagsRaw: String?, totalMinutes: Int): Set<DietaryTag> {
        val result = mutableSetOf<DietaryTag>()
        val combined = "${category.orEmpty()} ${tagsRaw.orEmpty()}".lowercase()
        if ("vegan" in combined) {
            result.add(DietaryTag.VEGAN)
            result.add(DietaryTag.VEGETARIAN)
        } else if ("vegetarian" in combined) {
            result.add(DietaryTag.VEGETARIAN)
        }
        if (totalMinutes <= 30) {
            result.add(DietaryTag.QUICK_MEAL)
        }
        return result
    }

    private fun inferGroup(name: String): IngredientGroup {
        val lower = name.lowercase()
        return when {
            listOf("chicken", "beef", "pork", "salmon", "fish", "prawn", "shrimp", "bacon", "lamb").any { it in lower } ->
                IngredientGroup.MEAT_FISH
            listOf("milk", "cheese", "butter", "cream", "yogurt", "egg").any { it in lower } ->
                IngredientGroup.DAIRY
            listOf("tomato", "onion", "garlic", "pepper", "carrot", "potato", "spinach", "lettuce", "cucumber").any { it in lower } ->
                IngredientGroup.PRODUCE
            listOf("salt", "oil", "sauce", "vinegar", "paprika", "cumin", "oregano", "basil", "honey").any { it in lower } ->
                IngredientGroup.SPICES
            listOf("apple", "lemon", "lime", "berry", "raspberry", "banana", "orange").any { it in lower } ->
                IngredientGroup.FRUITS
            else -> IngredientGroup.GROCERY
        }
    }
}

/** Контракт віддаленого джерела даних зовнішнього каталогу рецептів. */
interface RemoteMealDataSource {
    suspend fun searchMeals(query: String): List<MealDbItemDto>
    suspend fun fetchRandomMeal(): MealDbItemDto?
}

/** Реалізація віддаленого джерела даних на базі Retrofit2 та OkHttp3. */
class RetrofitMealDbDataSource(
    private val api: MealDbApiService
) : RemoteMealDataSource {

    override suspend fun searchMeals(query: String): List<MealDbItemDto> =
        api.searchByName(query.trim()).meals.orEmpty()

    override suspend fun fetchRandomMeal(): MealDbItemDto? =
        api.getRandomMeal().meals?.firstOrNull()

    companion object {
        private const val BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

        fun create(): RetrofitMealDbDataSource {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
            val api = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(MealDbApiService::class.java)
            return RetrofitMealDbDataSource(api)
        }
    }
}
