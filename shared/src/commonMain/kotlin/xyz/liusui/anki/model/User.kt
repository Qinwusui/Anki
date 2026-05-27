package xyz.liusui.anki.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val nickname: String,
    val avatar: String? = null,
    val signature: String? = null,
    val status: UserStatus = UserStatus.Offline
)

@Serializable
enum class UserStatus {
    Online, Busy, Away, Offline
}
