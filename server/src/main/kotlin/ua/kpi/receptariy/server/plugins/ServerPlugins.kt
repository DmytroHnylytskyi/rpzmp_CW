package ua.kpi.receptariy.server.plugins

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.gson.gson
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import ua.kpi.receptariy.server.config.ServerConfig
import ua.kpi.receptariy.server.model.ApiErrorResponse
import ua.kpi.receptariy.server.model.ApiInfoResponse
import ua.kpi.receptariy.server.model.HealthResponse
import ua.kpi.receptariy.server.security.JwtTokenService

const val AUTH_JWT_NAME = "auth-jwt"

/** Конфігурація JSON-серіалізації відповідей сервера через Gson. */
fun Application.configureSerialization() {
    install(ContentNegotiation) {
        gson {
            setPrettyPrinting()
        }
    }
}

/** Конфігурація журналювання HTTP-запитів. */
fun Application.configureMonitoring() {
    install(CallLogging)
}

/** Конфігурація політик CORS для клієнтських підключень. */
fun Application.configureCors() {
    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        anyHost()
    }
}

/** Централізована обробка винятків із поверненням структурованих JSON-помилок. */
fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse(400, cause.message ?: "Некоректні параметри запиту")
            )
        }
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiErrorResponse(500, cause.message ?: "Внутрішня помилка сервера")
            )
        }
    }
}

/** Конфігурація JWT-автентифікації для захищених ресурсів сервера. */
fun Application.configureSecurity(config: ServerConfig, jwtService: JwtTokenService) {
    install(Authentication) {
        jwt(AUTH_JWT_NAME) {
            realm = config.jwtRealm
            verifier(jwtService.verifier)
            validate { credential ->
                val userId = credential.payload.getClaim(JwtTokenService.CLAIM_USER_ID).asString()
                if (!userId.isNullOrBlank()) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse(401, "Необхідна дійсна авторизація Bearer JWT")
                )
            }
        }
    }
}

/** Базова маршрутизація серверної архітектури: діагностика, метадані API та перевірка сесії. */
fun Application.configureBaseRouting(config: ServerConfig) {
    routing {
        route("/api") {
            get("/health") {
                call.respond(
                    HealthResponse(
                        status = "OK",
                        service = "Receptariy Backend",
                        version = "1.0.0",
                        storageEngine = if (config.databaseUrl.contains("postgres", ignoreCase = true)) {
                            "PostgreSQL (Exposed)"
                        } else {
                            "SQLite (Exposed)"
                        },
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }

            get("/info") {
                call.respond(
                    ApiInfoResponse(
                        service = "Receptariy REST API",
                        version = "1.0.0",
                        endpoints = listOf(
                            "GET /api/health",
                            "GET /api/info",
                            "POST /api/auth/register",
                            "POST /api/auth/login",
                            "GET /api/session/check",
                            "GET|POST|PUT|DELETE /api/recipes",
                            "GET|PUT /api/favorites",
                            "GET|PUT /api/preferences",
                            "GET|PUT /api/shopping-list",
                            "GET|POST /api/recipes/{id}/reviews"
                        )
                    )
                )
            }

            authenticate(AUTH_JWT_NAME) {
                get("/session/check") {
                    val principal = call.principal<JWTPrincipal>()
                    val userId = principal?.payload?.getClaim(JwtTokenService.CLAIM_USER_ID)?.asString().orEmpty()
                    val email = principal?.payload?.getClaim(JwtTokenService.CLAIM_EMAIL)?.asString().orEmpty()
                    call.respond(
                        mapOf(
                            "authenticated" to true,
                            "userId" to userId,
                            "email" to email
                        )
                    )
                }
            }
        }
    }
}
