package ua.kpi.receptariy.server.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.transactions.TransactionManager
import org.jetbrains.exposed.sql.transactions.transaction
import ua.kpi.receptariy.server.config.ServerConfig
import java.sql.Connection

/** Таблиця облікових записів користувачів серверної бази даних. */
object UsersTable : Table("users") {
    val id = varchar("id", 64)
    val displayName = varchar("display_name", 120)
    val email = varchar("email", 180).uniqueIndex()
    val passwordHash = varchar("password_hash", 256)
    val createdAtMs = long("created_at_ms")

    override val primaryKey = PrimaryKey(id)
}

/** Таблиця синхронізованих кулінарних рецептів користувачів. */
object ServerRecipesTable : Table("recipes") {
    val id = varchar("id", 64)
    val ownerId = varchar("owner_id", 64).references(UsersTable.id, onDelete = ReferenceOption.CASCADE).index()
    val title = varchar("title", 200)
    val subtitle = varchar("subtitle", 240)
    val description = text("description")
    val category = varchar("category", 64)
    val cuisine = varchar("cuisine", 80)
    val difficulty = varchar("difficulty", 32)
    val prepTimeMinutes = integer("prep_time_minutes")
    val cookTimeMinutes = integer("cook_time_minutes")
    val defaultServings = integer("default_servings")
    val caloriesPerServing = integer("calories_per_serving")
    val proteinGrams = integer("protein_grams")
    val fatGrams = integer("fat_grams")
    val carbsGrams = integer("carbs_grams")
    val imageUrl = text("image_url")
    val videoUrl = text("video_url")
    val sourceName = varchar("source_name", 120)
    val sourceUrl = text("source_url")
    val rating = double("rating")
    val dietaryTagsCsv = text("dietary_tags_csv")
    val updatedAtMs = long("updated_at_ms")

    override val primaryKey = PrimaryKey(id)
}

/** Таблиця інгредієнтів серверних рецептів. */
object ServerIngredientsTable : Table("recipe_ingredients") {
    val id = varchar("id", 96)
    val recipeId = varchar("recipe_id", 64).references(ServerRecipesTable.id, onDelete = ReferenceOption.CASCADE).index()
    val sortOrder = integer("sort_order")
    val name = varchar("name", 160)
    val amount = double("amount")
    val unit = varchar("unit", 48)
    val groupName = varchar("group_name", 48)
    val isOptional = bool("is_optional")

    override val primaryKey = PrimaryKey(id)
}

/** Таблиця покрокових інструкцій приготування серверних рецептів. */
object ServerStepsTable : Table("recipe_steps") {
    val id = varchar("id", 96)
    val recipeId = varchar("recipe_id", 64).references(ServerRecipesTable.id, onDelete = ReferenceOption.CASCADE).index()
    val stepNumber = integer("step_number")
    val title = varchar("title", 180)
    val instruction = text("instruction")
    val timerSeconds = integer("timer_seconds")
    val tip = text("tip")

    override val primaryKey = PrimaryKey(id)
}

/** Таблиця синхронізованих обраних рецептів користувачів. */
object ServerFavoritesTable : Table("favorites") {
    val userId = varchar("user_id", 64).references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val recipeId = varchar("recipe_id", 64)
    val createdAtMs = long("created_at_ms")

    override val primaryKey = PrimaryKey(userId, recipeId)
}

/** Таблиця дієтичних та кулінарних уподобань користувачів. */
object ServerPreferencesTable : Table("user_preferences") {
    val userId = varchar("user_id", 64).references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val preferredDiet = varchar("preferred_diet", 64).nullable()
    val excludedIngredientsJson = text("excluded_ingredients_json")
    val favoriteCuisinesJson = text("favorite_cuisines_json")
    val defaultServings = integer("default_servings")
    val timerNotificationsEnabled = bool("timer_notifications_enabled")
    val keepScreenOnWhileCooking = bool("keep_screen_on_while_cooking")
    val hideExcludedByDefault = bool("hide_excluded_by_default")
    val updatedAtMs = long("updated_at_ms")

    override val primaryKey = PrimaryKey(userId)
}

/** Таблиця синхронізованого списку покупок користувачів. */
object ServerShoppingTable : Table("shopping_items") {
    val id = varchar("id", 96)
    val userId = varchar("user_id", 64).references(UsersTable.id, onDelete = ReferenceOption.CASCADE).index()
    val name = varchar("name", 180)
    val amount = double("amount")
    val unit = varchar("unit", 48)
    val groupName = varchar("group_name", 48)
    val recipeTitle = varchar("recipe_title", 200)
    val isChecked = bool("is_checked")
    val updatedAtMs = long("updated_at_ms")

    override val primaryKey = PrimaryKey(id)
}

/**
 * Таблиця користувацьких оцінок і відгуків до рецептів.
 *
 * Відгук прив'язаний до recipeId без зовнішнього ключа на recipes, оскільки
 * рецепт може походити із зовнішнього каталогу TheMealDB; тому видалення
 * серверного рецепта не каскадить відгуки.
 */
object ServerReviewsTable : Table("recipe_reviews") {
    val id = varchar("id", 64)
    val recipeId = varchar("recipe_id", 64).index()
    val userId = varchar("user_id", 64).references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val authorName = varchar("author_name", 120)
    val rating = integer("rating")
    val comment = text("comment")
    val createdAtMs = long("created_at_ms")

    override val primaryKey = PrimaryKey(id)
}

/** Фабрика ініціалізації реляційної БД сервера на основі Exposed та JDBC. */
object ServerDatabaseFactory {

    fun init(config: ServerConfig): Database {
        val isPostgres = config.databaseUrl.contains("postgres", ignoreCase = true)
        val driver = if (isPostgres) "org.postgresql.Driver" else "org.sqlite.JDBC"
        val jdbcUrl = if (!isPostgres && !config.databaseUrl.contains("foreign_keys")) {
            val separator = if (config.databaseUrl.contains("?")) "&" else "?"
            "${config.databaseUrl}${separator}foreign_keys=on"
        } else {
            config.databaseUrl
        }

        val database = Database.connect(url = jdbcUrl, driver = driver)
        if (!isPostgres) {
            TransactionManager.manager.defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE
        }

        transaction(database) {
            SchemaUtils.create(
                UsersTable,
                ServerRecipesTable,
                ServerIngredientsTable,
                ServerStepsTable,
                ServerFavoritesTable,
                ServerPreferencesTable,
                ServerShoppingTable,
                ServerReviewsTable
            )
        }
        return database
    }
}
