package xyz.liusui.anki.repository

import kotlinx.coroutines.flow.Flow
import xyz.liusui.anki.model.Chat
import xyz.liusui.anki.model.Message
import xyz.liusui.anki.network.WsMessage

interface ChatRepository {
    suspend fun connect()
    fun getChats(): Flow<List<Chat>>
    fun getMessages(chatId: String): Flow<List<Message>>
    fun getSignalingMessages(): Flow<WsMessage>
    suspend fun sendMessage(chatId: String, content: String, type: xyz.liusui.anki.model.MessageType = xyz.liusui.anki.model.MessageType.Text)
    suspend fun sendSignalingMessage(message: WsMessage)
    suspend fun uploadImage(byteArray: ByteArray): String
    suspend fun inviteToGroup(groupId: String, userId: String)
    suspend fun removeFromGroup(groupId: String, userId: String)
    suspend fun syncChats()
}
