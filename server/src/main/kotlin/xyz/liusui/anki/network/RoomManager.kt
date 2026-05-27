package xyz.liusui.anki.network

import java.util.concurrent.ConcurrentHashMap

class RoomManager {
    private val rooms = ConcurrentHashMap<String, MutableSet<String>>()

    fun joinRoom(roomId: String, userId: String) {
        rooms.computeIfAbsent(roomId) { mutableSetOf() }.add(userId)
    }

    fun leaveRoom(roomId: String, userId: String) {
        rooms[roomId]?.remove(userId)
        if (rooms[roomId]?.isEmpty() == true) {
            rooms.remove(roomId)
        }
    }

    fun getParticipants(roomId: String): List<String> {
        return rooms[roomId]?.toList() ?: emptyList()
    }
}
