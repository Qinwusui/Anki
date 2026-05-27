package xyz.liusui.anki.model

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

@Serializable
data class Message(
    val id: String,
    val senderId: String,
    val chatId: String,
    val content: String,
    val timestamp: Instant = Clock.System.now(),
    val status: MessageStatus = MessageStatus.Sent,
    val type: MessageType = MessageType.Text,
    val replyToId: String? = null
)

@Serializable
enum class MessageStatus {
    Sending, Sent, Delivered, Read, Failed
}

@Serializable
enum class MessageType {
    Text, Image, Voice, Video, File, Emoji
}

@Serializable
data class Chat(
    val id: String,
    val name: String,
    val lastMessage: Message? = null,
    val unreadCount: Int = 0,
    val avatar: String? = null,
    val type: ChatType = ChatType.Single
)

@Serializable
enum class ChatType {
    Single, Group
}
