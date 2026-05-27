package xyz.liusui.anki.model

import kotlinx.serialization.Serializable

@Serializable
data class Group(
    val id: String,
    val name: String,
    val ownerId: String,
    val members: List<GroupMember> = emptyList(),
    val announcement: String? = null,
    val avatar: String? = null
)

@Serializable
data class GroupMember(
    val user: User,
    val role: GroupRole = GroupRole.Member
)

@Serializable
enum class GroupRole {
    Owner, Admin, Member
}
