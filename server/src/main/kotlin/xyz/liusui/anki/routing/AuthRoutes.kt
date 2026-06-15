package xyz.liusui.anki.routing

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.transactions.transaction
import xyz.liusui.anki.db.Users
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.network.LoginRequest
import xyz.liusui.anki.service.TokenService

@Serializable
data class UserUpdateRequest(
    val nickname: String,
    val avatar: String? = null,
    val signature: String? = null
)

fun Route.authRoutes(tokenService: TokenService) {
    post("/auth/send-code") {
        call.respond(mapOf("success" to true, "message" to "Verification code sent."))
    }

    post("/login") {
        val request = call.receive<LoginRequest>()
        
        val user = transaction {
            val existing = Users.select { Users.phone eq request.phone }.singleOrNull()
            if (existing != null) {
                User(
                    id = existing[Users.id],
                    nickname = existing[Users.nickname],
                    avatar = existing[Users.avatar],
                    signature = existing[Users.signature],
                    status = UserStatus.valueOf(existing[Users.status])
                )
            } else {
                val newId = "user_${request.phone}"
                val newNickname = "User_${request.phone.takeLast(4)}"
                Users.insert {
                    it[Users.id] = newId
                    it[Users.phone] = request.phone
                    it[Users.nickname] = newNickname
                    it[Users.status] = UserStatus.Online.name
                }
                User(
                    id = newId,
                    nickname = newNickname,
                    avatar = null,
                    signature = null,
                    status = UserStatus.Online
                )
            }
        }
        
        val token = tokenService.generateToken(user)
        call.respond(AuthResponse(token, user))
    }

    authenticate("auth-jwt") {
        route("/user/profile") {
            get {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }
                val user = transaction {
                    Users.select { Users.id eq userId }.map {
                        User(
                            id = it[Users.id],
                            nickname = it[Users.nickname],
                            avatar = it[Users.avatar],
                            signature = it[Users.signature],
                            status = UserStatus.valueOf(it[Users.status])
                        )
                    }.singleOrNull()
                }
                if (user != null) {
                    call.respond(user)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }

            put {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@put
                }
                val updateRequest = call.receive<UserUpdateRequest>()
                transaction {
                    Users.update({ Users.id eq userId }) {
                        it[Users.nickname] = updateRequest.nickname
                        it[Users.avatar] = updateRequest.avatar
                        it[Users.signature] = updateRequest.signature
                    }
                }
                val updatedUser = transaction {
                    Users.select { Users.id eq userId }.map {
                        User(
                            id = it[Users.id],
                            nickname = it[Users.nickname],
                            avatar = it[Users.avatar],
                            signature = it[Users.signature],
                            status = UserStatus.valueOf(it[Users.status])
                        )
                    }.singleOrNull()
                }
                if (updatedUser != null) {
                    call.respond(updatedUser)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}
