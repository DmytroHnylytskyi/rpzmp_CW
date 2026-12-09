package ua.kpi.receptariy.server

import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import ua.kpi.receptariy.server.config.ServerConfig
import ua.kpi.receptariy.server.db.ServerDatabaseFactory
import ua.kpi.receptariy.server.plugins.configureBaseRouting
import ua.kpi.receptariy.server.plugins.configureCors
import ua.kpi.receptariy.server.plugins.configureMonitoring
import ua.kpi.receptariy.server.plugins.configureSecurity
import ua.kpi.receptariy.server.plugins.configureSerialization
import ua.kpi.receptariy.server.plugins.configureStatusPages
import ua.kpi.receptariy.server.repository.ExposedRecipeRepository
import ua.kpi.receptariy.server.repository.ExposedSyncRepository
import ua.kpi.receptariy.server.repository.ExposedUserRepository
import ua.kpi.receptariy.server.routes.configureApiRoutes
import ua.kpi.receptariy.server.security.JwtTokenService

/** Точка входу серверної частини застосунку «Рецептарій» на базі Ktor Netty. */
fun main() {
    val config = ServerConfig()
    embeddedServer(Netty, port = config.port, host = config.host) {
        receptariyServerModule(config)
    }.start(wait = true)
}

/** Основний модуль ініціалізації БД, плагінів, безпеки та REST-маршрутів Ktor. */
fun Application.receptariyServerModule(config: ServerConfig = ServerConfig()) {
    val database = ServerDatabaseFactory.init(config)
    val userRepository = ExposedUserRepository(database)
    val recipeRepository = ExposedRecipeRepository(database)
    val syncRepository = ExposedSyncRepository(database)
    val jwtService = JwtTokenService(config)

    configureSerialization()
    configureMonitoring()
    configureCors()
    configureStatusPages()
    configureSecurity(config, jwtService)
    configureBaseRouting(config)
    configureApiRoutes(
        userRepository = userRepository,
        recipeRepository = recipeRepository,
        syncRepository = syncRepository,
        jwtService = jwtService
    )
}
