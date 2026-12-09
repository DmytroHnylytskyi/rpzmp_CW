package ua.kpi.receptariy.server

import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import ua.kpi.receptariy.server.config.ServerConfig
import ua.kpi.receptariy.server.plugins.configureBaseRouting
import ua.kpi.receptariy.server.plugins.configureCors
import ua.kpi.receptariy.server.plugins.configureMonitoring
import ua.kpi.receptariy.server.plugins.configureSecurity
import ua.kpi.receptariy.server.plugins.configureSerialization
import ua.kpi.receptariy.server.plugins.configureStatusPages
import ua.kpi.receptariy.server.security.JwtTokenService

/** Точка входу серверної частини застосунку «Рецептарій» на базі Ktor Netty. */
fun main() {
    val config = ServerConfig()
    embeddedServer(Netty, port = config.port, host = config.host) {
        receptariyServerModule(config)
    }.start(wait = true)
}

/** Основний модуль ініціалізації плагінів, безпеки та маршрутизації Ktor. */
fun Application.receptariyServerModule(config: ServerConfig = ServerConfig()) {
    val jwtService = JwtTokenService(config)
    configureSerialization()
    configureMonitoring()
    configureCors()
    configureStatusPages()
    configureSecurity(config, jwtService)
    configureBaseRouting(config)
}
