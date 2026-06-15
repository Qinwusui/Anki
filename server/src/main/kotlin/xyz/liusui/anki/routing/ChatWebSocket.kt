package xyz.liusui.anki.routing

import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import xyz.liusui.anki.network.ConnectionManager
import xyz.liusui.anki.network.RoomManager
import xyz.liusui.anki.network.WsMessage
import xyz.liusui.anki.model.Message
import kotlinx.datetime.Clock
import java.util.UUID
import org.jetbrains.exposed.sql.select

fun Route.chatWebSocket(connectionManager: ConnectionManager, roomManager: RoomManager) {
    webSocket("/chat") {
        var currentUserId: String? = null
        try {
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    val message = Json.decodeFromString<WsMessage>(text)
                    
                    when (message) {
                        is WsMessage.Auth -> {
                            // In real app, verify JWT token
                            currentUserId = message.token // Using token as ID for WebRTC web testing
                            connectionManager.registerSession(currentUserId!!, this)
                        }
                        is WsMessage.JoinRoom -> {
                            if (currentUserId == null) return@webSocket
                            roomManager.joinRoom(message.roomId, currentUserId)
                            val participants = roomManager.getParticipants(message.roomId)
                            val info = Json.encodeToString<WsMessage>(WsMessage.RoomInfo(message.roomId, participants))
                            participants.forEach { id ->
                                connectionManager.getSession(id)?.send(Frame.Text(info))
                            }
                        }
                        is WsMessage.SendMessage -> {
                            if (currentUserId == null) return@webSocket
                            val newMessage = Message(
                                id = UUID.randomUUID().toString(),
                                senderId = currentUserId,
                                chatId = message.chatId,
                                content = message.content,
                                timestamp = Clock.System.now()
                            )
                            val response = Json.encodeToString<WsMessage>(WsMessage.NewMessage(newMessage))
                            
                            if (message.chatId.startsWith("group_")) {
                                val memberIds = org.jetbrains.exposed.sql.transactions.transaction {
                                    xyz.liusui.anki.db.GroupMembers
                                        .select { xyz.liusui.anki.db.GroupMembers.groupId eq message.chatId }
                                        .map { it[xyz.liusui.anki.db.GroupMembers.userId] }
                                }
                                memberIds.forEach { memberId ->
                                    connectionManager.getSession(memberId)?.send(Frame.Text(response))
                                }
                            } else {
                                connectionManager.getSession(message.chatId)?.send(Frame.Text(response))
                                connectionManager.getSession(currentUserId)?.send(Frame.Text(response))
                            }
                        }
                        // WebRTC Signaling Forwarding
                        is WsMessage.CallOffer -> {
                            if (currentUserId == null) return@webSocket
                            val forward = message.copy(senderUserId = currentUserId)
                            connectionManager.getSession(message.targetUserId)?.send(Frame.Text(Json.encodeToString<WsMessage>(forward)))
                        }
                        is WsMessage.CallAnswer -> {
                            if (currentUserId == null) return@webSocket
                            val forward = message.copy(senderUserId = currentUserId)
                            connectionManager.getSession(message.targetUserId)?.send(Frame.Text(Json.encodeToString<WsMessage>(forward)))
                        }
                        is WsMessage.IceCandidate -> {
                            if (currentUserId == null) return@webSocket
                            val forward = message.copy(senderUserId = currentUserId)
                            connectionManager.getSession(message.targetUserId)?.send(Frame.Text(Json.encodeToString<WsMessage>(forward)))
                        }
                        is WsMessage.CallEnd -> {
                            if (currentUserId == null) return@webSocket
                            val forward = message.copy(senderUserId = currentUserId)
                            connectionManager.getSession(message.targetUserId)?.send(Frame.Text(Json.encodeToString<WsMessage>(forward)))
                        }
                        else -> {}
                    }
                }
            }
        } finally {
            currentUserId?.let { connectionManager.removeSession(it) }
        }
    }
}
