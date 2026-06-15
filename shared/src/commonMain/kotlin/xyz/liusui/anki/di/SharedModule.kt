package xyz.liusui.anki.di

import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.websocket.*
import io.ktor.serialization.kotlinx.json.*
import org.koin.dsl.module
import xyz.liusui.anki.db.AnkiChatDb
import xyz.liusui.anki.db.DatabaseDriverFactory
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.repository.ChatRepository
import xyz.liusui.anki.repository.ChatRepositoryImpl
import xyz.liusui.anki.webrtc.WebRtcManager

fun sharedModule(driverFactory: DatabaseDriverFactory, webRtcManager: WebRtcManager) = module {
    single { AnkiChatDb(driverFactory.createDriver()) }
    single { webRtcManager }
    
    single {
        HttpClient {
            install(ContentNegotiation) {
                json()
            }
            install(WebSockets)
        }
    }
    
    single { AuthRepository(get(), get()) }
    single<ChatRepository> { ChatRepositoryImpl(get(), get()) }
}
