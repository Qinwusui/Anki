package xyz.liusui.anki.network

import io.ktor.server.websocket.*
import java.util.*
import java.util.concurrent.ConcurrentHashMap

class ConnectionManager {
    private val sessions = ConcurrentHashMap<String, DefaultWebSocketServerSession>()

    fun registerSession(userId: String, session: DefaultWebSocketServerSession) {
        sessions[userId] = session
    }

    fun removeSession(userId: String) {
        sessions.remove(userId)
    }

    fun getSession(userId: String): DefaultWebSocketServerSession? {
        return sessions[userId]
    }
    
    fun getAllSessions(): Map<String, DefaultWebSocketServerSession> = sessions
}
