package xyz.liusui.anki.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import xyz.liusui.anki.db.AnkiChatDb
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.network.LoginRequest

class AuthRepository(
    private val client: HttpClient,
    private val db: AnkiChatDb
) {
    private val queries = db.ankiChatDbQueries

    suspend fun login(phone: String, smsCode: String): AuthResponse {
        return client.post("http://localhost:8080/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(phone, smsCode))
        }.body()
    }

    fun saveToken(token: String) {
        queries.insertSetting("jwt_token", token)
    }

    fun getToken(): String? {
        return queries.selectSetting("jwt_token").executeAsOneOrNull()?.value_
    }

    fun clearToken() {
        queries.deleteSetting("jwt_token")
    }
}
