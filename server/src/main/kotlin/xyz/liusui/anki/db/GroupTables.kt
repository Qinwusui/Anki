package xyz.liusui.anki.db

import org.jetbrains.exposed.sql.Table

object Groups : Table() {
    val id = varchar("id", 50)
    val name = varchar("name", 100)
    val ownerId = varchar("owner_id", 50) references Users.id
    val announcement = varchar("announcement", 500).nullable()
    val avatar = varchar("avatar", 255).nullable()
    override val primaryKey = PrimaryKey(id)
}

object GroupMembers : Table() {
    val groupId = varchar("group_id", 50) references Groups.id
    val userId = varchar("user_id", 50) references Users.id
    val role = varchar("role", 20)
    override val primaryKey = PrimaryKey(groupId, userId)
}
