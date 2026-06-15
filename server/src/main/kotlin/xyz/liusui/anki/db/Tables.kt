package xyz.liusui.anki.db

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.kotlin.datetime.timestamp

object Users : Table() {
    val id = varchar("id", 50)
    val phone = varchar("phone", 20).uniqueIndex()
    val nickname = varchar("nickname", 50)
    val avatar = varchar("avatar", 255).nullable()
    val signature = varchar("signature", 255).nullable()
    val status = varchar("status", 20)
    override val primaryKey = PrimaryKey(id)
}

object Chats : Table() {
    val id = varchar("id", 50)
    val name = varchar("name", 100)
    val avatar = varchar("avatar", 255).nullable()
    val type = varchar("type", 20)
    override val primaryKey = PrimaryKey(id)
}

object Messages : Table() {
    val id = varchar("id", 50)
    val chatId = varchar("chat_id", 50) references Chats.id
    val senderId = varchar("sender_id", 50) references Users.id
    val content = text("content")
    val timestamp = timestamp("timestamp")
    val status = varchar("status", 20)
    val type = varchar("type", 20)
    override val primaryKey = PrimaryKey(id)
}

object FriendRequests : Table() {
    val id = varchar("id", 50)
    val senderId = varchar("sender_id", 50) references Users.id
    val receiverId = varchar("receiver_id", 50) references Users.id
    val greeting = varchar("greeting", 255).nullable()
    val status = varchar("status", 20) // PENDING, ACCEPTED, REJECTED
    override val primaryKey = PrimaryKey(id)
}
