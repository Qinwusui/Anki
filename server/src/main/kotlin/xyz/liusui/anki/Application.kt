package xyz.liusui.anki

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.server.http.content.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.koin.ktor.ext.inject
import org.koin.ktor.plugin.Koin
import org.koin.dsl.module
import xyz.liusui.anki.db.*
import xyz.liusui.anki.network.ConnectionManager
import xyz.liusui.anki.network.RoomManager
import xyz.liusui.anki.routing.authRoutes
import xyz.liusui.anki.routing.chatWebSocket
import xyz.liusui.anki.routing.uploadRoutes
import xyz.liusui.anki.routing.contactRoutes
import xyz.liusui.anki.routing.groupRoutes
import xyz.liusui.anki.service.TokenService
import kotlin.time.Duration.Companion.seconds
import java.io.File

fun main(args: Array<String>): Unit = EngineMain.main(args)

val serverModule = module {
    single { ConnectionManager() }
    single { RoomManager() }
    single { TokenService("mysecret", "xyz.liusui.anki", "ankichat-users") }
}

fun Application.module() {
    install(Koin) {
        modules(serverModule)
    }
    
    val tokenService by inject<TokenService>()

    install(Authentication) {
        jwt("auth-jwt") {
            verifier(tokenService.verifier)
            validate { credential ->
                if (credential.payload.getClaim("userId").asString() != "") {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
        }
    }
    
    install(ContentNegotiation) {
        json()
    }
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 15.seconds
        maxFrameSize = Long.MAX_VALUE
        masking = false
    }

    // Initialize Database
    Database.connect("jdbc:h2:file:./ankichat_db", driver = "org.h2.Driver")
    transaction {
        SchemaUtils.create(Users, Chats, Messages, Groups, GroupMembers, FriendRequests)
    }

    val connectionManager by inject<ConnectionManager>()
    val roomManager by inject<RoomManager>()

    routing {
        authRoutes(tokenService)
        contactRoutes()
        groupRoutes()
        chatWebSocket(connectionManager, roomManager)
        uploadRoutes()
        staticFiles("/uploads", File("./uploads"))
        staticFiles("/", File("./web")) {
            default("index.html")
        }
    }
}
