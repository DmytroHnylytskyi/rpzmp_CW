package ua.kpi.receptariy.server.config

/** Конфігурація серверного модуля Ktor із підтримкою змінних середовища. */
data class ServerConfig(
    val host: String = System.getenv("SERVER_HOST") ?: "0.0.0.0",
    val port: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080,
    val jwtSecret: String = System.getenv("JWT_SECRET") ?: "receptariy-kpi-2026-dev-secret-key",
    val jwtIssuer: String = System.getenv("JWT_ISSUER") ?: "ua.kpi.receptariy.server",
    val jwtAudience: String = System.getenv("JWT_AUDIENCE") ?: "receptariy-android-client",
    val jwtRealm: String = "Receptariy API",
    val jwtTtlMs: Long = 7L * 24L * 60L * 60L * 1000L,
    val databaseUrl: String = System.getenv("DB_URL") ?: "jdbc:sqlite:receptariy_server.db"
)
