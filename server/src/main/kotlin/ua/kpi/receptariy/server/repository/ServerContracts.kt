package ua.kpi.receptariy.server.repository

import ua.kpi.receptariy.server.model.PreferencesDto
import ua.kpi.receptariy.server.model.RecipeDto
import ua.kpi.receptariy.server.model.ReviewDto
import ua.kpi.receptariy.server.model.ShoppingItemDto

/** Внутрішній запис облікового запису користувача на сервері. */
data class StoredUser(
    val id: String,
    val displayName: String,
    val email: String,
    val passwordHash: String
)

/** Контракт серверного сховища облікових записів користувачів. */
interface ServerUserRepository {
    fun findByEmail(email: String): StoredUser?
    fun findById(userId: String): StoredUser?
    fun createUser(displayName: String, email: String, passwordHash: String): StoredUser
}

/** Контракт серверного сховища кулінарних рецептів та відгуків. */
interface ServerRecipeRepository {
    fun listByOwner(ownerId: String): List<RecipeDto>
    fun upsert(ownerId: String, recipe: RecipeDto): RecipeDto
    fun delete(ownerId: String, recipeId: String): Boolean
    fun listReviews(recipeId: String): List<ReviewDto>
    fun addReview(recipeId: String, userId: String, authorName: String, rating: Int, comment: String): ReviewDto
}

/** Контракт серверної синхронізації обраного, вподобань та списку покупок. */
interface ServerSyncRepository {
    fun getFavorites(userId: String): List<String>
    fun replaceFavorites(userId: String, recipeIds: List<String>): List<String>
    fun getPreferences(userId: String): PreferencesDto
    fun savePreferences(userId: String, preferences: PreferencesDto): PreferencesDto
    fun getShoppingList(userId: String): List<ShoppingItemDto>
    fun replaceShoppingList(userId: String, items: List<ShoppingItemDto>): List<ShoppingItemDto>
}
