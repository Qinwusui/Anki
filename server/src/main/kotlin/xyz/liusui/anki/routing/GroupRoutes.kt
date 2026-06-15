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
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.transactions.transaction
import xyz.liusui.anki.db.Groups
import xyz.liusui.anki.db.GroupMembers
import xyz.liusui.anki.model.Group
import java.util.UUID

@Serializable
data class CreateGroupPayload(
    val name: String,
    val avatar: String? = null,
    val members: List<String>
)

@Serializable
data class GroupMembersPayload(
    val userIds: List<String>
)

fun Route.groupRoutes() {
    authenticate("auth-jwt") {
        route("/groups") {
            post {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }
                val payload = call.receive<CreateGroupPayload>()
                val groupId = "group_${UUID.randomUUID().toString().replace("-", "").take(8)}"
                
                val group = transaction {
                    Groups.insert {
                        it[Groups.id] = groupId
                        it[Groups.name] = payload.name
                        it[Groups.ownerId] = userId
                        it[Groups.avatar] = payload.avatar
                    }
                    
                    GroupMembers.insert {
                        it[GroupMembers.groupId] = groupId
                        it[GroupMembers.userId] = userId
                        it[GroupMembers.role] = "OWNER"
                    }
                    
                    payload.members.forEach { memberId ->
                        GroupMembers.insert {
                            it[GroupMembers.groupId] = groupId
                            it[GroupMembers.userId] = memberId
                            it[GroupMembers.role] = "MEMBER"
                        }
                    }
                    
                    Group(
                        id = groupId,
                        name = payload.name,
                        ownerId = userId,
                        announcement = null,
                        avatar = payload.avatar
                    )
                }
                call.respond(group)
            }
            
            route("/{groupId}/members") {
                post {
                    val groupId = call.parameters["groupId"]
                    if (groupId == null) {
                        call.respond(HttpStatusCode.BadRequest)
                        return@post
                    }
                    val payload = call.receive<GroupMembersPayload>()
                    transaction {
                        payload.userIds.forEach { memberId ->
                            GroupMembers.insert {
                                it[GroupMembers.groupId] = groupId
                                it[GroupMembers.userId] = memberId
                                it[GroupMembers.role] = "MEMBER"
                            }
                        }
                    }
                    call.respond(mapOf("success" to true))
                }
                
                delete {
                    val groupId = call.parameters["groupId"]
                    if (groupId == null) {
                        call.respond(HttpStatusCode.BadRequest)
                        return@delete
                    }
                    val payload = call.receive<GroupMembersPayload>()
                    transaction {
                        payload.userIds.forEach { memberId ->
                            GroupMembers.deleteWhere { 
                                (GroupMembers.groupId eq groupId) and (GroupMembers.userId eq memberId)
                            }
                        }
                    }
                    call.respond(mapOf("success" to true))
                }
            }
        }
    }
}
