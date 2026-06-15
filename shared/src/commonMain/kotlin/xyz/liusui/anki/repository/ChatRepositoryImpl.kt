package xyz.liusui.anki.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.serialization.kotlinx.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.Json
import xyz.liusui.anki.db.AnkiChatDb
import xyz.liusui.anki.model.*
import xyz.liusui.anki.network.WsMessage
import io.ktor.websocket.*
import kotlinx.coroutines.channels.consumeEach
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

class ChatRepositoryImpl(
    private val db: AnkiChatDb,
    private val client: HttpClient,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ChatRepository {

    private val chatQueries = db.ankiChatDbQueries
    private var webSocketSession: DefaultClientWebSocketSession? = null
    private val _signalingMessages = MutableSharedFlow<WsMessage>(extraBufferCapacity = 64)

    override suspend fun connect() {
        val token = chatQueries.selectSetting("jwt_token").executeAsOneOrNull()?.value_ ?: return
        client.webSocket(host = "localhost", port = 8080, path = "/chat") {
            webSocketSession = this
            send(Frame.Text(Json.encodeToString<WsMessage>(WsMessage.Auth(token))))
            incoming.consumeEach { frame ->
                if (frame is Frame.Text) {
                    val message = Json.decodeFromString<WsMessage>(frame.readText())
                    handleIncomingWsMessage(message)
                }
            }
        }
    }

    private fun handleIncomingWsMessage(message: WsMessage) {
        when (message) {
            is WsMessage.NewMessage -> {
                val msg = message.message
                chatQueries.insertMessage(
                    id = msg.id,
                    chatId = msg.chatId,
                    senderId = msg.senderId,
                    content = msg.content,
                    timestamp = msg.timestamp.toEpochMilliseconds(),
                    status = msg.status.name,
                    type = msg.type.name,
                    replyToId = msg.replyToId
                )
            }
            is WsMessage.CallOffer, 
            is WsMessage.CallAnswer, 
            is WsMessage.IceCandidate, 
            is WsMessage.CallEnd -> {
                _signalingMessages.tryEmit(message)
            }
            else -> {}
        }
    }

    override fun getSignalingMessages(): Flow<WsMessage> = _signalingMessages.asSharedFlow()

    override suspend fun sendSignalingMessage(message: WsMessage) {
        webSocketSession?.send(Frame.Text(Json.encodeToString<WsMessage>(message)))
    }

    override fun getChats(): Flow<List<Chat>> {
        return chatQueries.selectAllChats().asFlow().mapToList(dispatcher).map { entities ->
            entities.map { entity ->
                Chat(
                    id = entity.id,
                    name = entity.name,
                    avatar = entity.avatar,
                    unreadCount = entity.unreadCount.toInt(),
                    type = ChatType.valueOf(entity.type)
                )
            }
        }
    }

    override fun getMessages(chatId: String): Flow<List<Message>> {
        return chatQueries.selectMessagesByChatId(chatId).asFlow().mapToList(dispatcher).map { entities ->
            entities.map { entity ->
                Message(
                    id = entity.id,
                    senderId = entity.senderId,
                    chatId = entity.chatId,
                    content = entity.content,
                    timestamp = kotlinx.datetime.Instant.fromEpochMilliseconds(entity.timestamp),
                    status = MessageStatus.valueOf(entity.status),
                    type = MessageType.valueOf(entity.type)
                )
            }
        }
    }

    override suspend fun sendMessage(chatId: String, content: String, type: MessageType) {
        webSocketSession?.send(Frame.Text(Json.encodeToString<WsMessage>(WsMessage.SendMessage(chatId, content, type))))
    }

    override suspend fun uploadImage(byteArray: ByteArray): String {
        return "/uploads/mock_image.jpg"
    }

    override suspend fun inviteToGroup(groupId: String, userId: String) {
        webSocketSession?.send(Frame.Text(Json.encodeToString<WsMessage>(WsMessage.InviteMember(groupId, userId))))
    }

    override suspend fun removeFromGroup(groupId: String, userId: String) {
        webSocketSession?.send(Frame.Text(Json.encodeToString<WsMessage>(WsMessage.RemoveMember(groupId, userId))))
    }

    override suspend fun syncChats() {
        // Implementation for sync
    }
}
