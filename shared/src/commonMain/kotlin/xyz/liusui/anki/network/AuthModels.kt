package xyz.liusui.anki.network

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val phone: String,
    val smsCode: String
)

@Serializable
data class AuthResponse(
    val token: String,
    val user: xyz.liusui.anki.model.User
)
