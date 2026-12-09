package ua.kpi.receptariy.server.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import ua.kpi.receptariy.server.db.ServerFavoritesTable
import ua.kpi.receptariy.server.db.ServerIngredientsTable
import ua.kpi.receptariy.server.db.ServerPreferencesTable
import ua.kpi.receptariy.server.db.ServerRecipesTable
import ua.kpi.receptariy.server.db.ServerReviewsTable
import ua.kpi.receptariy.server.db.ServerShoppingTable
import ua.kpi.receptariy.server.db.ServerStepsTable
import ua.kpi.receptariy.server.db.UsersTable
import ua.kpi.receptariy.server.model.CookingStepDto
import ua.kpi.receptariy.server.model.IngredientDto
import ua.kpi.receptariy.server.model.PreferencesDto
import ua.kpi.receptariy.server.model.RecipeDto
import ua.kpi.receptariy.server.model.ReviewDto
import ua.kpi.receptariy.server.model.ShoppingItemDto
import java.util.UUID

/** Реалізація сховища облікових записів користувачів на базі Exposed SQL. */
class ExposedUserRepository(
    private val database: Database
) : ServerUserRepository {

    override fun findByEmail(email: String): StoredUser? = transaction(database) {
        val normalized = email.trim().lowercase()
        UsersTable
            .selectAll()
            .where { UsersTable.email eq normalized }
            .singleOrNull()
            ?.toStoredUser()
    }

    override fun findById(userId: String): StoredUser? = transaction(database) {
        UsersTable
            .selectAll()
            .where { UsersTable.id eq userId }
            .singleOrNull()
            ?.toStoredUser()
    }

    override fun createUser(displayName: String, email: String, passwordHash: String): StoredUser =
        transaction(database) {
            val id = "usr-${UUID.randomUUID()}"
            val normalizedEmail = email.trim().lowercase()
            val cleanName = displayName.trim()
            UsersTable.insert {
                it[UsersTable.id] = id
                it[UsersTable.displayName] = cleanName
                it[UsersTable.email] = normalizedEmail
                it[UsersTable.passwordHash] = passwordHash
                it[UsersTable.createdAtMs] = System.currentTimeMillis()
            }
            StoredUser(
                id = id,
                displayName = cleanName,
                email = normalizedEmail,
                passwordHash = passwordHash
            )
        }

    private fun ResultRow.toStoredUser(): StoredUser = StoredUser(
        id = this[UsersTable.id],
        displayName = this[UsersTable.displayName],
        email = this[UsersTable.email],
        passwordHash = this[UsersTable.passwordHash]
    )
}

/** Реалізація серверного сховища рецептів і відгуків на базі Exposed SQL. */
class ExposedRecipeRepository(
    private val database: Database
) : ServerRecipeRepository {

    override fun listByOwner(ownerId: String): List<RecipeDto> = transaction(database) {
        ServerRecipesTable
            .selectAll()
            .where { ServerRecipesTable.ownerId eq ownerId }
            .orderBy(ServerRecipesTable.updatedAtMs, SortOrder.DESC)
            .map { row ->
                val recipeId = row[ServerRecipesTable.id]
                val ingredients = ServerIngredientsTable
                    .selectAll()
                    .where { ServerIngredientsTable.recipeId eq recipeId }
                    .orderBy(ServerIngredientsTable.sortOrder, SortOrder.ASC)
                    .map { ingRow ->
                        IngredientDto(
                            id = ingRow[ServerIngredientsTable.id],
                            name = ingRow[ServerIngredientsTable.name],
                            amount = ingRow[ServerIngredientsTable.amount],
                            unit = ingRow[ServerIngredientsTable.unit],
                            group = ingRow[ServerIngredientsTable.groupName],
                            isOptional = ingRow[ServerIngredientsTable.isOptional]
                        )
                    }
                val steps = ServerStepsTable
                    .selectAll()
                    .where { ServerStepsTable.recipeId eq recipeId }
                    .orderBy(ServerStepsTable.stepNumber, SortOrder.ASC)
                    .map { stepRow ->
                        CookingStepDto(
                            stepNumber = stepRow[ServerStepsTable.stepNumber],
                            title = stepRow[ServerStepsTable.title],
                            instruction = stepRow[ServerStepsTable.instruction],
                            timerSeconds = stepRow[ServerStepsTable.timerSeconds],
                            tip = stepRow[ServerStepsTable.tip]
                        )
                    }
                RecipeDto(
                    id = recipeId,
                    ownerId = ownerId,
                    title = row[ServerRecipesTable.title],
                    subtitle = row[ServerRecipesTable.subtitle],
                    description = row[ServerRecipesTable.description],
                    category = row[ServerRecipesTable.category],
                    cuisine = row[ServerRecipesTable.cuisine],
                    difficulty = row[ServerRecipesTable.difficulty],
                    prepTimeMinutes = row[ServerRecipesTable.prepTimeMinutes],
                    cookTimeMinutes = row[ServerRecipesTable.cookTimeMinutes],
                    defaultServings = row[ServerRecipesTable.defaultServings],
                    caloriesPerServing = row[ServerRecipesTable.caloriesPerServing],
                    proteinGrams = row[ServerRecipesTable.proteinGrams],
                    fatGrams = row[ServerRecipesTable.fatGrams],
                    carbsGrams = row[ServerRecipesTable.carbsGrams],
                    imageUrl = row[ServerRecipesTable.imageUrl],
                    videoUrl = row[ServerRecipesTable.videoUrl],
                    sourceName = row[ServerRecipesTable.sourceName],
                    sourceUrl = row[ServerRecipesTable.sourceUrl],
                    rating = row[ServerRecipesTable.rating],
                    dietaryTags = row[ServerRecipesTable.dietaryTagsCsv]
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    ingredients = ingredients,
                    steps = steps
                )
            }
    }

    override fun upsert(ownerId: String, recipe: RecipeDto): RecipeDto = transaction(database) {
        val targetId = recipe.id.ifBlank { "srv-${UUID.randomUUID()}" }
        val now = System.currentTimeMillis()
        val existingRow = ServerRecipesTable
            .selectAll()
            .where { ServerRecipesTable.id eq targetId }
            .singleOrNull()

        if (existingRow != null && existingRow[ServerRecipesTable.ownerId] != ownerId) {
            throw IllegalArgumentException("Редагування чужого рецепта заборонено")
        }

        if (existingRow == null) {
            ServerRecipesTable.insert {
                it[id] = targetId
                it[ServerRecipesTable.ownerId] = ownerId
                it[title] = recipe.title
                it[subtitle] = recipe.subtitle
                it[description] = recipe.description
                it[category] = recipe.category
                it[cuisine] = recipe.cuisine
                it[difficulty] = recipe.difficulty
                it[prepTimeMinutes] = recipe.prepTimeMinutes
                it[cookTimeMinutes] = recipe.cookTimeMinutes
                it[defaultServings] = recipe.defaultServings
                it[caloriesPerServing] = recipe.caloriesPerServing
                it[proteinGrams] = recipe.proteinGrams
                it[fatGrams] = recipe.fatGrams
                it[carbsGrams] = recipe.carbsGrams
                it[imageUrl] = recipe.imageUrl
                it[videoUrl] = recipe.videoUrl
                it[sourceName] = recipe.sourceName
                it[sourceUrl] = recipe.sourceUrl
                it[rating] = recipe.rating
                it[dietaryTagsCsv] = recipe.dietaryTags.joinToString(",")
                it[updatedAtMs] = now
            }
        } else {
            ServerRecipesTable.update({ ServerRecipesTable.id eq targetId }) {
                it[title] = recipe.title
                it[subtitle] = recipe.subtitle
                it[description] = recipe.description
                it[category] = recipe.category
                it[cuisine] = recipe.cuisine
                it[difficulty] = recipe.difficulty
                it[prepTimeMinutes] = recipe.prepTimeMinutes
                it[cookTimeMinutes] = recipe.cookTimeMinutes
                it[defaultServings] = recipe.defaultServings
                it[caloriesPerServing] = recipe.caloriesPerServing
                it[proteinGrams] = recipe.proteinGrams
                it[fatGrams] = recipe.fatGrams
                it[carbsGrams] = recipe.carbsGrams
                it[imageUrl] = recipe.imageUrl
                it[videoUrl] = recipe.videoUrl
                it[sourceName] = recipe.sourceName
                it[sourceUrl] = recipe.sourceUrl
                it[rating] = recipe.rating
                it[dietaryTagsCsv] = recipe.dietaryTags.joinToString(",")
                it[updatedAtMs] = now
            }
            ServerIngredientsTable.deleteWhere { ServerIngredientsTable.recipeId eq targetId }
            ServerStepsTable.deleteWhere { ServerStepsTable.recipeId eq targetId }
        }

        val savedIngredients = recipe.ingredients.mapIndexed { idx, ing ->
            val ingId = ing.id.ifBlank { "${targetId}_ing_$idx" }
            ServerIngredientsTable.insert {
                it[id] = ingId
                it[recipeId] = targetId
                it[sortOrder] = idx
                it[name] = ing.name
                it[amount] = ing.amount
                it[unit] = ing.unit
                it[groupName] = ing.group
                it[isOptional] = ing.isOptional
            }
            ing.copy(id = ingId)
        }

        val savedSteps = recipe.steps.mapIndexed { idx, step ->
            val stepNumber = if (step.stepNumber > 0) step.stepNumber else idx + 1
            ServerStepsTable.insert {
                it[id] = "${targetId}_step_$stepNumber"
                it[recipeId] = targetId
                it[ServerStepsTable.stepNumber] = stepNumber
                it[title] = step.title
                it[instruction] = step.instruction
                it[timerSeconds] = step.timerSeconds
                it[tip] = step.tip
            }
            step.copy(stepNumber = stepNumber)
        }

        recipe.copy(
            id = targetId,
            ownerId = ownerId,
            ingredients = savedIngredients,
            steps = savedSteps
        )
    }

    override fun delete(ownerId: String, recipeId: String): Boolean = transaction(database) {
        val deleted = ServerRecipesTable.deleteWhere {
            (ServerRecipesTable.id eq recipeId) and (ServerRecipesTable.ownerId eq ownerId)
        }
        deleted > 0
    }

    override fun listReviews(recipeId: String): List<ReviewDto> = transaction(database) {
        ServerReviewsTable
            .selectAll()
            .where { ServerReviewsTable.recipeId eq recipeId }
            .orderBy(ServerReviewsTable.createdAtMs, SortOrder.DESC)
            .map { row ->
                ReviewDto(
                    id = row[ServerReviewsTable.id],
                    recipeId = row[ServerReviewsTable.recipeId],
                    userId = row[ServerReviewsTable.userId],
                    authorName = row[ServerReviewsTable.authorName],
                    rating = row[ServerReviewsTable.rating],
                    comment = row[ServerReviewsTable.comment],
                    createdAtMs = row[ServerReviewsTable.createdAtMs]
                )
            }
    }

    override fun addReview(
        recipeId: String,
        userId: String,
        authorName: String,
        rating: Int,
        comment: String
    ): ReviewDto = transaction(database) {
        val id = "rev-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val safeRating = rating.coerceIn(1, 5)
        val cleanComment = comment.trim()
        ServerReviewsTable.insert {
            it[ServerReviewsTable.id] = id
            it[ServerReviewsTable.recipeId] = recipeId
            it[ServerReviewsTable.userId] = userId
            it[ServerReviewsTable.authorName] = authorName
            it[ServerReviewsTable.rating] = safeRating
            it[ServerReviewsTable.comment] = cleanComment
            it[ServerReviewsTable.createdAtMs] = now
        }
        ReviewDto(
            id = id,
            recipeId = recipeId,
            userId = userId,
            authorName = authorName,
            rating = safeRating,
            comment = cleanComment,
            createdAtMs = now
        )
    }
}

/** Реалізація серверної синхронізації обраного, вподобань та списку покупок на базі Exposed SQL. */
class ExposedSyncRepository(
    private val database: Database
) : ServerSyncRepository {

    private val gson = Gson()
    private val stringListType = object : TypeToken<List<String>>() {}.type

    override fun getFavorites(userId: String): List<String> = transaction(database) {
        ServerFavoritesTable
            .selectAll()
            .where { ServerFavoritesTable.userId eq userId }
            .orderBy(ServerFavoritesTable.createdAtMs, SortOrder.DESC)
            .map { it[ServerFavoritesTable.recipeId] }
    }

    override fun replaceFavorites(userId: String, recipeIds: List<String>): List<String> =
        transaction(database) {
            val cleaned = recipeIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val now = System.currentTimeMillis()
            ServerFavoritesTable.deleteWhere { ServerFavoritesTable.userId eq userId }
            cleaned.forEachIndexed { idx, recipeId ->
                ServerFavoritesTable.insert {
                    it[ServerFavoritesTable.userId] = userId
                    it[ServerFavoritesTable.recipeId] = recipeId
                    it[ServerFavoritesTable.createdAtMs] = now - idx
                }
            }
            cleaned
        }

    override fun getPreferences(userId: String): PreferencesDto = transaction(database) {
        val row = ServerPreferencesTable
            .selectAll()
            .where { ServerPreferencesTable.userId eq userId }
            .singleOrNull()
            ?: return@transaction PreferencesDto()

        val excluded: List<String> = runCatching {
            gson.fromJson<List<String>>(row[ServerPreferencesTable.excludedIngredientsJson], stringListType)
        }.getOrNull().orEmpty()

        val cuisines: List<String> = runCatching {
            gson.fromJson<List<String>>(row[ServerPreferencesTable.favoriteCuisinesJson], stringListType)
        }.getOrNull().orEmpty()

        PreferencesDto(
            preferredDiet = row[ServerPreferencesTable.preferredDiet],
            excludedIngredients = excluded,
            favoriteCuisines = cuisines,
            defaultServings = row[ServerPreferencesTable.defaultServings],
            timerNotificationsEnabled = row[ServerPreferencesTable.timerNotificationsEnabled],
            keepScreenOnWhileCooking = row[ServerPreferencesTable.keepScreenOnWhileCooking],
            hideExcludedByDefault = row[ServerPreferencesTable.hideExcludedByDefault]
        )
    }

    override fun savePreferences(userId: String, preferences: PreferencesDto): PreferencesDto =
        transaction(database) {
            val now = System.currentTimeMillis()
            val exists = ServerPreferencesTable
                .selectAll()
                .where { ServerPreferencesTable.userId eq userId }
                .count() > 0

            val excludedJson = gson.toJson(preferences.excludedIngredients)
            val cuisinesJson = gson.toJson(preferences.favoriteCuisines)

            if (exists) {
                ServerPreferencesTable.update({ ServerPreferencesTable.userId eq userId }) {
                    it[preferredDiet] = preferences.preferredDiet
                    it[excludedIngredientsJson] = excludedJson
                    it[favoriteCuisinesJson] = cuisinesJson
                    it[defaultServings] = preferences.defaultServings
                    it[timerNotificationsEnabled] = preferences.timerNotificationsEnabled
                    it[keepScreenOnWhileCooking] = preferences.keepScreenOnWhileCooking
                    it[hideExcludedByDefault] = preferences.hideExcludedByDefault
                    it[updatedAtMs] = now
                }
            } else {
                ServerPreferencesTable.insert {
                    it[ServerPreferencesTable.userId] = userId
                    it[preferredDiet] = preferences.preferredDiet
                    it[excludedIngredientsJson] = excludedJson
                    it[favoriteCuisinesJson] = cuisinesJson
                    it[defaultServings] = preferences.defaultServings
                    it[timerNotificationsEnabled] = preferences.timerNotificationsEnabled
                    it[keepScreenOnWhileCooking] = preferences.keepScreenOnWhileCooking
                    it[hideExcludedByDefault] = preferences.hideExcludedByDefault
                    it[updatedAtMs] = now
                }
            }
            preferences
        }

    override fun getShoppingList(userId: String): List<ShoppingItemDto> = transaction(database) {
        ServerShoppingTable
            .selectAll()
            .where { ServerShoppingTable.userId eq userId }
            .orderBy(ServerShoppingTable.updatedAtMs, SortOrder.DESC)
            .map { row ->
                ShoppingItemDto(
                    id = row[ServerShoppingTable.id],
                    name = row[ServerShoppingTable.name],
                    amount = row[ServerShoppingTable.amount],
                    unit = row[ServerShoppingTable.unit],
                    group = row[ServerShoppingTable.groupName],
                    recipeTitle = row[ServerShoppingTable.recipeTitle],
                    isChecked = row[ServerShoppingTable.isChecked]
                )
            }
    }

    override fun replaceShoppingList(userId: String, items: List<ShoppingItemDto>): List<ShoppingItemDto> =
        transaction(database) {
            val now = System.currentTimeMillis()
            ServerShoppingTable.deleteWhere { ServerShoppingTable.userId eq userId }
            items.mapIndexed { idx, item ->
                val itemId = item.id.ifBlank { "srv-shop-${UUID.randomUUID()}" }
                ServerShoppingTable.insert {
                    it[id] = itemId
                    it[ServerShoppingTable.userId] = userId
                    it[name] = item.name
                    it[amount] = item.amount
                    it[unit] = item.unit
                    it[groupName] = item.group
                    it[recipeTitle] = item.recipeTitle
                    it[isChecked] = item.isChecked
                    it[updatedAtMs] = now - idx
                }
                item.copy(id = itemId)
            }
        }
}
