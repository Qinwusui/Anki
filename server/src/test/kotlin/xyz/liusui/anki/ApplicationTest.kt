package xyz.liusui.anki

import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.network.LoginRequest
import kotlin.test.*

class ApplicationTest {
    @Test
    fun testLogin() = testApplication {
        application {
            module()
        }
        val client = createClient {
            install(ContentNegotiation) {
                json()
            }
        }
        val response = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("123456789", "123456"))
        }
        
        assertEquals(HttpStatusCode.OK, response.status)
        val authResponse = Json.decodeFromString<AuthResponse>(response.bodyAsText())
        assertTrue(authResponse.token.isNotEmpty())
        assertEquals("User_6789", authResponse.user.nickname)
    }
}
