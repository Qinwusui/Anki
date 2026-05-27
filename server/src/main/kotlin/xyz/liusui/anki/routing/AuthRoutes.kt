package xyz.liusui.anki.routing

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.network.LoginRequest
import xyz.liusui.anki.service.TokenService

fun Route.authRoutes(tokenService: TokenService) {
    post("/login") {
        val request = call.receive<LoginRequest>()
        // Mocking login logic - in real app, verify phone/code in DB
        val mockUser = User(
            id = "user_${request.phone}",
            nickname = "User_${request.phone.takeLast(4)}",
            status = UserStatus.Online
        )
        val token = tokenService.generateToken(mockUser)
        call.respond(AuthResponse(token, mockUser))
    }
}
