package xyz.liusui.anki.network

import kotlinx.serialization.Serializable
import xyz.liusui.anki.model.Message

@Serializable
sealed interface WsMessage {
    @Serializable
    data class Auth(val token: String) : WsMessage

    @Serializable
    data class SendMessage(val chatId: String, val content: String, val type: xyz.liusui.anki.model.MessageType = xyz.liusui.anki.model.MessageType.Text) : WsMessage

    @Serializable
    data class NewMessage(val message: Message) : WsMessage

    @Serializable
    data class MessageRead(val messageId: String, val chatId: String) : WsMessage

    @Serializable
    data class CreateGroup(val name: String, val members: List<String>) : WsMessage

    @Serializable
    data class GroupCreated(val group: xyz.liusui.anki.model.Group) : WsMessage

    @Serializable
    data class InviteMember(val groupId: String, val userId: String) : WsMessage

    @Serializable
    data class RemoveMember(val groupId: String, val userId: String) : WsMessage

    @Serializable
    data class MemberUpdated(val groupId: String, val member: xyz.liusui.anki.model.GroupMember, val action: MemberAction) : WsMessage

    @Serializable
    enum class MemberAction { Added, Removed }

    // WebRTC Signaling
    @Serializable
    data class CallOffer(
        val targetUserId: String, 
        val sdp: String, 
        val senderUserId: String = "", 
        val mode: xyz.liusui.anki.webrtc.ConferenceMode = xyz.liusui.anki.webrtc.ConferenceMode.P2P
    ) : WsMessage

    @Serializable
    data class CallAnswer(val targetUserId: String, val sdp: String, val senderUserId: String = "") : WsMessage

    @Serializable
    data class IceCandidate(val targetUserId: String, val sdp: String, val sdpMid: String, val sdpMLineIndex: Int, val senderUserId: String = "") : WsMessage

    @Serializable
    data class JoinRoom(val roomId: String) : WsMessage

    @Serializable
    data class RoomInfo(val roomId: String, val participantIds: List<String>) : WsMessage

    @Serializable
    data class CallEnd(val targetUserId: String, val senderUserId: String = "") : WsMessage

    @Serializable
    data class Error(val message: String) : WsMessage
}
