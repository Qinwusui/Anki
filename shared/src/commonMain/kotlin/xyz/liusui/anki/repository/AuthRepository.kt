package xyz.liusui.anki.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.network.LoginRequest

class AuthRepository(private val client: HttpClient) {
    suspend fun login(phone: String, smsCode: String): AuthResponse {
        return client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(phone, smsCode))
        }.body()
    }
}
