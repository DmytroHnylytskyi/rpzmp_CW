package ua.kpi.receptariy.server

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.server.config.ServerConfig
import ua.kpi.receptariy.server.model.AuthResponse
import ua.kpi.receptariy.server.model.CookingStepDto
import ua.kpi.receptariy.server.model.FavoritesSyncPayload
import ua.kpi.receptariy.server.model.IngredientDto
import ua.kpi.receptariy.server.model.LoginRequest
import ua.kpi.receptariy.server.model.PreferencesDto
import ua.kpi.receptariy.server.model.RecipeDto
import ua.kpi.receptariy.server.model.RegisterRequest
import ua.kpi.receptariy.server.model.ReviewDto
import ua.kpi.receptariy.server.model.ReviewRequest
import ua.kpi.receptariy.server.model.ShoppingItemDto
import java.io.File

/** Інтеграційні тести серверної БД Exposed/SQLite та повного набору REST-маршрутів. */
class ServerIntegrationTest {

    private val gson = Gson()

    private fun isolatedConfig(): Pair<ServerConfig, File> {
        val dbFile = File.createTempFile("receptariy_srv_test_", ".db")
        dbFile.deleteOnExit()
        return ServerConfig(
            jwtSecret = "test-integration-secret-key-2026",
            databaseUrl = "jdbc:sqlite:${dbFile.absolutePath}"
        ) to dbFile
    }

    @Test
    fun authRegisterLoginConflictAndUnauthorizedFlow() = testApplication {
        val (config, dbFile) = isolatedConfig()
        application { receptariyServerModule(config) }

        val registerResp = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(RegisterRequest("Дмитро Гнилицький", "dmytro@kpi.ua", "Secret123")))
        }
        assertEquals(HttpStatusCode.Created, registerResp.status)
        val auth = gson.fromJson(registerResp.bodyAsText(), AuthResponse::class.java)
        assertTrue(auth.token.isNotBlank())
        assertEquals("dmytro@kpi.ua", auth.email)

        val duplicateResp = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(RegisterRequest("Інший", "dmytro@kpi.ua", "Secret123")))
        }
        assertEquals(HttpStatusCode.Conflict, duplicateResp.status)

        val badLogin = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(LoginRequest("dmytro@kpi.ua", "WrongPass")))
        }
        assertEquals(HttpStatusCode.Unauthorized, badLogin.status)

        val goodLogin = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(LoginRequest("dmytro@kpi.ua", "Secret123")))
        }
        assertEquals(HttpStatusCode.OK, goodLogin.status)

        val sessionCheck = client.get("/api/session/check") {
            header(HttpHeaders.Authorization, "Bearer ${auth.token}")
        }
        assertEquals(HttpStatusCode.OK, sessionCheck.status)
        assertTrue(sessionCheck.bodyAsText().contains("dmytro@kpi.ua"))
        dbFile.delete()
    }

    @Test
    fun recipesCrudAndOwnerIsolationWorkInSqlite() = testApplication {
        val (config, dbFile) = isolatedConfig()
        application { receptariyServerModule(config) }

        val tokenA = gson.fromJson(
            client.post("/api/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(RegisterRequest("Користувач А", "usera@kpi.ua", "Pass1234")))
            }.bodyAsText(),
            AuthResponse::class.java
        ).token

        val tokenB = gson.fromJson(
            client.post("/api/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(RegisterRequest("Користувач Б", "userb@kpi.ua", "Pass1234")))
            }.bodyAsText(),
            AuthResponse::class.java
        ).token

        val payload = RecipeDto(
            id = "usr-borshch-1",
            title = "Авторський борщ",
            subtitle = "Сімейний рецепт",
            description = "Класичний рецепт із квасолею",
            category = "SOUP",
            cuisine = "Українська",
            difficulty = "MEDIUM",
            prepTimeMinutes = 20,
            cookTimeMinutes = 50,
            defaultServings = 4,
            caloriesPerServing = 290,
            proteinGrams = 14,
            fatGrams = 10,
            carbsGrams = 34,
            dietaryTags = listOf("GLUTEN_FREE"),
            ingredients = listOf(IngredientDto("i1", "Буряк", 300.0, "г", "PRODUCE")),
            steps = listOf(CookingStepDto(1, "Бульйон", "Варіть основу 30 хв", 1800))
        )

        val createResp = client.post("/api/recipes") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(payload))
        }
        assertEquals(HttpStatusCode.Created, createResp.status)

        val listResp = client.get("/api/recipes") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.OK, listResp.status)
        val listType = object : TypeToken<List<RecipeDto>>() {}.type
        val list: List<RecipeDto> = gson.fromJson(listResp.bodyAsText(), listType)
        assertEquals(1, list.size)
        assertEquals("Авторський борщ", list.first().title)
        assertEquals(1, list.first().ingredients.size)

        val updateResp = client.put("/api/recipes/usr-borshch-1") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(payload.copy(title = "Авторський борщ оновлений")))
        }
        assertEquals(HttpStatusCode.OK, updateResp.status)
        assertTrue(updateResp.bodyAsText().contains("Авторський борщ оновлений"))

        val forbiddenEdit = client.put("/api/recipes/usr-borshch-1") {
            header(HttpHeaders.Authorization, "Bearer $tokenB")
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(payload.copy(title = "Спроба чужої зміни")))
        }
        assertEquals(HttpStatusCode.BadRequest, forbiddenEdit.status)

        val delResp = client.delete("/api/recipes/usr-borshch-1") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.OK, delResp.status)

        val delAgain = client.delete("/api/recipes/usr-borshch-1") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.NotFound, delAgain.status)
        dbFile.delete()
    }

    @Test
    fun favoritesPreferencesShoppingAndReviewsPersistRoundTrip() = testApplication {
        val (config, dbFile) = isolatedConfig()
        application { receptariyServerModule(config) }

        val token = gson.fromJson(
            client.post("/api/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(RegisterRequest("Тест Синхронізації", "sync@kpi.ua", "Sync1234")))
            }.bodyAsText(),
            AuthResponse::class.java
        ).token

        val favPut = client.put("/api/favorites") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(FavoritesSyncPayload(listOf("borshch-ua", "syrnyky-ua"))))
        }
        assertEquals(HttpStatusCode.OK, favPut.status)
        val favGet = gson.fromJson(
            client.get("/api/favorites") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.bodyAsText(),
            FavoritesSyncPayload::class.java
        )
        assertEquals(listOf("borshch-ua", "syrnyky-ua"), favGet.recipeIds)

        val prefPut = client.put("/api/preferences") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(
                gson.toJson(
                    PreferencesDto(
                        preferredDiet = "VEGETARIAN",
                        excludedIngredients = listOf("арахіс"),
                        favoriteCuisines = listOf("Українська", "Італійська"),
                        defaultServings = 4
                    )
                )
            )
        }
        assertEquals(HttpStatusCode.OK, prefPut.status)
        val prefGet = gson.fromJson(
            client.get("/api/preferences") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.bodyAsText(),
            PreferencesDto::class.java
        )
        assertEquals("VEGETARIAN", prefGet.preferredDiet)
        assertEquals(listOf("арахіс"), prefGet.excludedIngredients)

        val shopPut = client.put("/api/shopping-list") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(
                gson.toJson(
                    listOf(ShoppingItemDto("s1", "Сир кисломолочний", 400.0, "г", "DAIRY", "Сирники", false))
                )
            )
        }
        assertEquals(HttpStatusCode.OK, shopPut.status)
        val shopType = object : TypeToken<List<ShoppingItemDto>>() {}.type
        val shopGet: List<ShoppingItemDto> = gson.fromJson(
            client.get("/api/shopping-list") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.bodyAsText(),
            shopType
        )
        assertEquals(1, shopGet.size)
        assertEquals("Сир кисломолочний", shopGet.first().name)

        val revPost = client.post("/api/recipes/borshch-ua/reviews") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(gson.toJson(ReviewRequest(5, "Смачний класичний рецепт")))
        }
        assertEquals(HttpStatusCode.Created, revPost.status)
        val revType = object : TypeToken<List<ReviewDto>>() {}.type
        val revGet: List<ReviewDto> = gson.fromJson(
            client.get("/api/recipes/borshch-ua/reviews") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.bodyAsText(),
            revType
        )
        assertEquals(1, revGet.size)
        assertEquals(5, revGet.first().rating)
        dbFile.delete()
    }
    @Test
    fun partialPayloadsAreNormalizedWithDefaults() = testApplication {
        val (config, dbFile) = isolatedConfig()
        application { receptariyServerModule(config) }

        val token = gson.fromJson(
            client.post("/api/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(gson.toJson(RegisterRequest("Мінімальний Тест", "minimal@kpi.ua", "Secret123")))
            }.bodyAsText(),
            AuthResponse::class.java
        ).token

        val recipeJson = """{"title":"Мінімальний рецепт","category":"SOUP","cuisine":"Українська","difficulty":"EASY","prepTimeMinutes":10,"cookTimeMinutes":5,"defaultServings":2,"caloriesPerServing":100,"proteinGrams":1,"fatGrams":1,"carbsGrams":1}"""
        val createResp = client.post("/api/recipes") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(recipeJson)
        }
        assertEquals(HttpStatusCode.Created, createResp.status)
        val created = gson.fromJson(createResp.bodyAsText(), RecipeDto::class.java)
        assertTrue(created.id.isNotBlank())

        val updateJson = """{"title":"Оновлений мінімальний рецепт","category":"SOUP","cuisine":"Українська","difficulty":"EASY","prepTimeMinutes":10,"cookTimeMinutes":5,"defaultServings":2,"caloriesPerServing":100,"proteinGrams":1,"fatGrams":1,"carbsGrams":1}"""
        val updateResp = client.put("/api/recipes/${created.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(updateJson)
        }
        assertEquals(HttpStatusCode.OK, updateResp.status)

        val shoppingJson = """[{"id":"s1","name":"Сіль","amount":1.0,"unit":"г"}]"""
        val shoppingResp = client.put("/api/shopping-list") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(shoppingJson)
        }
        assertEquals(HttpStatusCode.OK, shoppingResp.status)
        assertTrue(shoppingResp.bodyAsText().contains("Сіль"))

        val favoritesResp = client.put("/api/favorites") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("{}")
        }
        assertEquals(HttpStatusCode.OK, favoritesResp.status)

        dbFile.delete()
    }
}
