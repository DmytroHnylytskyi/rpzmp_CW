package ua.kpi.receptariy.server.routes

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import ua.kpi.receptariy.server.model.ApiErrorResponse
import ua.kpi.receptariy.server.model.AuthResponse
import ua.kpi.receptariy.server.model.FavoritesSyncPayload
import ua.kpi.receptariy.server.model.LoginRequest
import ua.kpi.receptariy.server.model.PreferencesDto
import ua.kpi.receptariy.server.model.RecipeDto
import ua.kpi.receptariy.server.model.RegisterRequest
import ua.kpi.receptariy.server.model.ReviewRequest
import ua.kpi.receptariy.server.model.ShoppingItemDto
import ua.kpi.receptariy.server.plugins.AUTH_JWT_NAME
import ua.kpi.receptariy.server.repository.ServerRecipeRepository
import ua.kpi.receptariy.server.repository.ServerSyncRepository
import ua.kpi.receptariy.server.repository.ServerUserRepository
import ua.kpi.receptariy.server.security.JwtTokenService
import ua.kpi.receptariy.server.security.PasswordHasher

/** Реєстрація REST-маршрутів автентифікації, рецептів, синхронізації та відгуків. */
fun Application.configureApiRoutes(
    userRepository: ServerUserRepository,
    recipeRepository: ServerRecipeRepository,
    syncRepository: ServerSyncRepository,
    jwtService: JwtTokenService
) {
    routing {
        route("/api") {
            route("/auth") {
                post("/register") {
                    val req = call.receive<RegisterRequest>()
                    val displayName = req.displayName.trim()
                    val email = req.email.trim().lowercase()
                    val password = req.password

                    require(displayName.length >= 2) { "Ім'я користувача має містити щонайменше 2 символи" }
                    require(email.contains("@") && email.contains(".")) { "Некоректний формат електронної пошти" }
                    require(password.length >= 6) { "Пароль має містити щонайменше 6 символів" }

                    if (userRepository.findByEmail(email) != null) {
                        call.respond(
                            HttpStatusCode.Conflict,
                            ApiErrorResponse(409, "Користувач із такою електронною поштою вже зареєстрований")
                        )
                        return@post
                    }

                    val created = userRepository.createUser(
                        displayName = displayName,
                        email = email,
                        passwordHash = PasswordHasher.hash(password)
                    )
                    val token = jwtService.generateToken(created.id, created.email)
                    call.respond(
                        HttpStatusCode.Created,
                        AuthResponse(
                            token = token,
                            userId = created.id,
                            displayName = created.displayName,
                            email = created.email
                        )
                    )
                }

                post("/login") {
                    val req = call.receive<LoginRequest>()
                    val email = req.email.trim().lowercase()
                    val user = userRepository.findByEmail(email)
                    if (user == null || !PasswordHasher.verify(req.password, user.passwordHash)) {
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            ApiErrorResponse(401, "Невірна електронна пошта або пароль")
                        )
                        return@post
                    }
                    val token = jwtService.generateToken(user.id, user.email)
                    call.respond(
                        HttpStatusCode.OK,
                        AuthResponse(
                            token = token,
                            userId = user.id,
                            displayName = user.displayName,
                            email = user.email
                        )
                    )
                }
            }

            authenticate(AUTH_JWT_NAME) {
                route("/recipes") {
                    get {
                        val userId = call.requireUserId()
                        call.respond(recipeRepository.listByOwner(userId))
                    }

                    post {
                        val userId = call.requireUserId()
                        val body = call.receiveRecipeDto()
                        require(body.title.trim().length >= 2) { "Назва рецепта є обов'язковою" }
                        val saved = recipeRepository.upsert(userId, body)
                        call.respond(HttpStatusCode.Created, saved)
                    }

                    put("/{id}") {
                        val userId = call.requireUserId()
                        val recipeId = call.parameters["id"].orEmpty()
                        require(recipeId.isNotBlank()) { "Ідентифікатор рецепта відсутній" }
                        val body = call.receiveRecipeDto().copy(id = recipeId)
                        require(body.title.trim().length >= 2) { "Назва рецепта є обов'язковою" }
                        val saved = recipeRepository.upsert(userId, body)
                        call.respond(HttpStatusCode.OK, saved)
                    }

                    delete("/{id}") {
                        val userId = call.requireUserId()
                        val recipeId = call.parameters["id"].orEmpty()
                        val removed = recipeRepository.delete(userId, recipeId)
                        if (removed) {
                            call.respond(HttpStatusCode.OK, mapOf("deleted" to true, "id" to recipeId))
                        } else {
                            call.respond(
                                HttpStatusCode.NotFound,
                                ApiErrorResponse(404, "Рецепт із зазначеним ідентифікатором не знайдено")
                            )
                        }
                    }

                    get("/{id}/reviews") {
                        val recipeId = call.parameters["id"].orEmpty()
                        call.respond(recipeRepository.listReviews(recipeId))
                    }

                    post("/{id}/reviews") {
                        val userId = call.requireUserId()
                        val recipeId = call.parameters["id"].orEmpty()
                        val req = call.receiveReviewRequest()
                        require(req.rating in 1..5) { "Оцінка має бути в межах від 1 до 5" }
                        require(req.comment.trim().isNotEmpty()) { "Текст коментаря не може бути порожнім" }
                        val authorName = userRepository.findById(userId)?.displayName ?: "Користувач"
                        val created = recipeRepository.addReview(
                            recipeId = recipeId,
                            userId = userId,
                            authorName = authorName,
                            rating = req.rating,
                            comment = req.comment
                        )
                        call.respond(HttpStatusCode.Created, created)
                    }
                }

                route("/favorites") {
                    get {
                        val userId = call.requireUserId()
                        call.respond(FavoritesSyncPayload(syncRepository.getFavorites(userId)))
                    }

                    put {
                        val userId = call.requireUserId()
                        val payload = call.receiveFavoritesPayload()
                        val saved = syncRepository.replaceFavorites(userId, payload.recipeIds)
                        call.respond(FavoritesSyncPayload(saved))
                    }
                }

                route("/preferences") {
                    get {
                        val userId = call.requireUserId()
                        call.respond(syncRepository.getPreferences(userId))
                    }

                    put {
                        val userId = call.requireUserId()
                        val payload = call.receivePreferencesDto()
                        call.respond(syncRepository.savePreferences(userId, payload))
                    }
                }

                route("/shopping-list") {
                    get {
                        val userId = call.requireUserId()
                        call.respond(syncRepository.getShoppingList(userId))
                    }

                    put {
                        val userId = call.requireUserId()
                        val payload = call.receiveShoppingItems()
                        call.respond(syncRepository.replaceShoppingList(userId, payload))
                    }
                }
            }
        }
    }
}

private val apiGson = Gson()

private suspend fun ApplicationCall.receiveJsonObject(): JsonObject {
    val raw = receiveText()
    val element = runCatching { JsonParser.parseString(raw) }.getOrNull()
    require(element != null && element.isJsonObject) { "Очікується JSON-об'єкт" }
    return element.asJsonObject
}

private fun JsonObject.putString(name: String, value: String) {
    if (!has(name) || get(name).isJsonNull) addProperty(name, value)
}

private fun JsonObject.putNumber(name: String, value: Number) {
    if (!has(name) || get(name).isJsonNull) addProperty(name, value)
}

private fun JsonObject.putBoolean(name: String, value: Boolean) {
    if (!has(name) || get(name).isJsonNull) addProperty(name, value)
}

private fun JsonObject.ensureArray(name: String): JsonArray {
    val existing = get(name)
    if (existing != null && existing.isJsonArray) return existing.asJsonArray
    val array = JsonArray()
    add(name, array)
    return array
}

private fun normalizeIngredient(obj: JsonObject) {
    obj.putString("id", "")
    obj.putString("name", "")
    obj.putNumber("amount", 0.0)
    obj.putString("unit", "")
    obj.putString("group", "OTHER")
    obj.putBoolean("isOptional", false)
}

private fun normalizeStep(obj: JsonObject) {
    obj.putNumber("stepNumber", 0)
    obj.putString("title", "")
    obj.putString("instruction", "")
    obj.putNumber("timerSeconds", 0)
    obj.putString("tip", "")
}

private fun normalizeRecipe(obj: JsonObject) {
    obj.putString("id", "")
    obj.putString("ownerId", "")
    obj.putString("title", "")
    obj.putString("subtitle", "")
    obj.putString("description", "")
    obj.putString("category", "")
    obj.putString("cuisine", "")
    obj.putString("difficulty", "")
    obj.putNumber("prepTimeMinutes", 0)
    obj.putNumber("cookTimeMinutes", 0)
    obj.putNumber("defaultServings", 1)
    obj.putNumber("caloriesPerServing", 0)
    obj.putNumber("proteinGrams", 0)
    obj.putNumber("fatGrams", 0)
    obj.putNumber("carbsGrams", 0)
    obj.putString("imageUrl", "")
    obj.putString("videoUrl", "")
    obj.putString("sourceName", "Сервер Рецептарій")
    obj.putString("sourceUrl", "")
    obj.putNumber("rating", 5.0)
    obj.ensureArray("dietaryTags")
    val ingredients = obj.ensureArray("ingredients")
    ingredients.forEach { if (it.isJsonObject) normalizeIngredient(it.asJsonObject) }
    val steps = obj.ensureArray("steps")
    steps.forEach { if (it.isJsonObject) normalizeStep(it.asJsonObject) }
}

private fun normalizeShopping(obj: JsonObject) {
    obj.putString("id", "")
    obj.putString("name", "")
    obj.putNumber("amount", 0.0)
    obj.putString("unit", "")
    obj.putString("group", "OTHER")
    obj.putString("recipeTitle", "")
    obj.putBoolean("isChecked", false)
}

private suspend fun ApplicationCall.receiveRecipeDto(): RecipeDto {
    val obj = receiveJsonObject()
    normalizeRecipe(obj)
    return apiGson.fromJson(obj, RecipeDto::class.java)
}

private suspend fun ApplicationCall.receiveShoppingItems(): List<ShoppingItemDto> {
    val raw = receiveText()
    val element = runCatching { JsonParser.parseString(raw) }.getOrNull()
    require(element != null && element.isJsonArray) { "Очікується JSON-масив позицій списку покупок" }
    val array = element.asJsonArray
    array.forEach { if (it.isJsonObject) normalizeShopping(it.asJsonObject) }
    return apiGson.fromJson(array, Array<ShoppingItemDto>::class.java).toList()
}

private suspend fun ApplicationCall.receiveFavoritesPayload(): FavoritesSyncPayload {
    val obj = receiveJsonObject()
    obj.ensureArray("recipeIds")
    return apiGson.fromJson(obj, FavoritesSyncPayload::class.java)
}

private suspend fun ApplicationCall.receivePreferencesDto(): PreferencesDto {
    val obj = receiveJsonObject()
    obj.ensureArray("excludedIngredients")
    obj.ensureArray("favoriteCuisines")
    obj.putNumber("defaultServings", 2)
    obj.putBoolean("timerNotificationsEnabled", true)
    obj.putBoolean("keepScreenOnWhileCooking", true)
    obj.putBoolean("hideExcludedByDefault", false)
    return apiGson.fromJson(obj, PreferencesDto::class.java)
}

private suspend fun ApplicationCall.receiveReviewRequest(): ReviewRequest {
    val obj = receiveJsonObject()
    obj.putNumber("rating", 0)
    obj.putString("comment", "")
    return apiGson.fromJson(obj, ReviewRequest::class.java)
}

private fun io.ktor.server.application.ApplicationCall.requireUserId(): String =
    principal<JWTPrincipal>()
        ?.payload
        ?.getClaim(JwtTokenService.CLAIM_USER_ID)
        ?.asString()
        ?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException("Ідентифікатор користувача відсутній у JWT-токені")
