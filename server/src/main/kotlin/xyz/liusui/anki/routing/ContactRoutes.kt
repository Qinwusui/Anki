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
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.transactions.transaction
import xyz.liusui.anki.db.FriendRequests
import xyz.liusui.anki.db.Users
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import java.util.UUID

@Serializable
data class FriendRequestPayload(
    val targetUserId: String,
    val greeting: String? = null
)

@Serializable
data class HandleRequestPayload(
    val requestId: String,
    val action: String // ACCEPT or REJECT
)

fun Route.contactRoutes() {
    authenticate("auth-jwt") {
        route("/contacts") {
            get {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }

                val friends = transaction {
                    val senderRequestIds = FriendRequests
                        .select { (FriendRequests.senderId eq userId) and (FriendRequests.status eq "ACCEPTED") }
                        .map { it[FriendRequests.receiverId] }

                    val receiverRequestIds = FriendRequests
                        .select { (FriendRequests.receiverId eq userId) and (FriendRequests.status eq "ACCEPTED") }
                        .map { it[FriendRequests.senderId] }

                    val friendIds = (senderRequestIds + receiverRequestIds).distinct()

                    Users.select { Users.id inList friendIds }.map {
                        User(
                            id = it[Users.id],
                            nickname = it[Users.nickname],
                            avatar = it[Users.avatar],
                            signature = it[Users.signature],
                            status = UserStatus.valueOf(it[Users.status])
                        )
                    }
                }
                call.respond(friends)
            }

            post("/request") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }
                val request = call.receive<FriendRequestPayload>()
                val reqId = "req_${UUID.randomUUID().toString().replace("-", "").take(8)}"
                transaction {
                    FriendRequests.insert {
                        it[FriendRequests.id] = reqId
                        it[FriendRequests.senderId] = userId
                        it[FriendRequests.receiverId] = request.targetUserId
                        it[FriendRequests.greeting] = request.greeting
                        it[FriendRequests.status] = "PENDING"
                    }
                }
                call.respond(mapOf("success" to true, "requestId" to reqId))
            }

            put("/request/handle") {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@put
                }
                val payload = call.receive<HandleRequestPayload>()
                transaction {
                    val statusStr = if (payload.action == "ACCEPT") "ACCEPTED" else "REJECTED"
                    FriendRequests.update({ FriendRequests.id eq payload.requestId }) {
                        it[FriendRequests.status] = statusStr
                    }
                }
                call.respond(mapOf("success" to true))
            }
        }
    }
}
