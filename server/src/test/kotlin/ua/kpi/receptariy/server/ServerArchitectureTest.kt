package ua.kpi.receptariy.server

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.receptariy.server.config.ServerConfig
import ua.kpi.receptariy.server.security.JwtTokenService
import ua.kpi.receptariy.server.security.PasswordHasher
import java.io.File

/** Тести серверної архітектури Ktor, криптографічного хешування та JWT-автентифікації. */
class ServerArchitectureTest {

    private fun testConfig(): ServerConfig {
        val dbFile = File.createTempFile("receptariy_arch_test_", ".db").apply { deleteOnExit() }
        return ServerConfig(
            jwtSecret = "test-secret-receptariy-2026",
            databaseUrl = "jdbc:sqlite:${dbFile.absolutePath}"
        )
    }

    @Test
    fun passwordHasherProducesSaltedHashAndVerifiesCorrectly() {
        val hashA = PasswordHasher.hash("ChefPass2026")
        val hashB = PasswordHasher.hash("ChefPass2026")
        assertNotEquals(hashA, hashB)
        assertTrue(PasswordHasher.verify("ChefPass2026", hashA))
        assertFalse(PasswordHasher.verify("WrongPassword", hashA))
    }

    @Test
    fun jwtTokenServiceGeneratesVerifiableToken() {
        val service = JwtTokenService(testConfig())
        val token = service.generateToken("user-1", "chef@kpi.ua")
        val decoded = service.verifier.verify(token)
        assertEquals("user-1", decoded.getClaim(JwtTokenService.CLAIM_USER_ID).asString())
        assertEquals("chef@kpi.ua", decoded.getClaim(JwtTokenService.CLAIM_EMAIL).asString())
    }

    @Test
    fun healthAndInfoEndpointsRespondWithExpectedMetadata() = testApplication {
        val cfg = testConfig()
        application {
            receptariyServerModule(cfg)
        }
        val health = client.get("/api/health")
        assertEquals(HttpStatusCode.OK, health.status)
        assertTrue(health.bodyAsText().contains("\"status\": \"OK\""))
        assertTrue(health.bodyAsText().contains("SQLite"))

        val info = client.get("/api/info")
        assertEquals(HttpStatusCode.OK, info.status)
        assertTrue(info.bodyAsText().contains("/api/recipes"))
    }

    @Test
    fun protectedSessionEndpointRejectsMissingTokenAndAcceptsValidJwt() = testApplication {
        val cfg = testConfig()
        application {
            receptariyServerModule(cfg)
        }
        val unauthorized = client.get("/api/session/check")
        assertEquals(HttpStatusCode.Unauthorized, unauthorized.status)

        val token = JwtTokenService(cfg).generateToken("u-42", "student@kpi.ua")
        val authorized = client.get("/api/session/check") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, authorized.status)
        val body = authorized.bodyAsText()
        assertTrue(body.contains("\"authenticated\": true"))
        assertTrue(body.contains("u-42"))
    }
}
