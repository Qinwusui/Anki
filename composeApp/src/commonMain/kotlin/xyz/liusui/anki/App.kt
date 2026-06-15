package xyz.liusui.anki

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.*
import xyz.liusui.anki.ui.main.MainScreen
import xyz.liusui.anki.ui.login.LoginScreen
import xyz.liusui.anki.ui.conference.ConferenceScreen
import xyz.liusui.anki.ui.theme.AnkiChatTheme
import org.koin.compose.KoinApplication
import xyz.liusui.anki.di.sharedModule
import xyz.liusui.anki.di.appModule
import xyz.liusui.anki.db.DatabaseDriverFactory
import xyz.liusui.anki.webrtc.WebRtcManager

import org.koin.compose.koinInject
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.repository.ChatRepository
import kotlinx.coroutines.launch

enum class Screen {
    Login, Home, Conference
}

@Composable
fun App(driverFactory: DatabaseDriverFactory, webRtcManager: WebRtcManager) {
    KoinApplication(application = {
        modules(sharedModule(driverFactory, webRtcManager), appModule)
    }) {
        AnkiChatTheme {
            var currentScreen by remember { mutableStateOf(Screen.Login) }
            var targetUserId by remember { mutableStateOf<String?>(null) }
            
            val authRepository = koinInject<AuthRepository>()
            val chatRepository = koinInject<ChatRepository>()
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                val token = authRepository.getToken()
                if (token != null) {
                    currentScreen = Screen.Home
                    scope.launch {
                        try {
                            chatRepository.connect()
                        } catch (e: Exception) {
                            println("Auto-connect WebSocket failed: ${e.message}")
                        }
                    }
                }
            }

            Crossfade(targetState = currentScreen) { screen ->
                when (screen) {
                    Screen.Login -> LoginScreen(
                        onNavigateToHome = { 
                            currentScreen = Screen.Home 
                            scope.launch {
                                try {
                                    chatRepository.connect()
                                } catch (e: Exception) {
                                    println("Login connect WebSocket failed: ${e.message}")
                                }
                            }
                        }
                    )
                    Screen.Home -> MainScreen(
                        onNavigateToConference = { userId ->
                            targetUserId = userId
                            currentScreen = Screen.Conference
                        }
                    )
                    Screen.Conference -> ConferenceScreen(
                        targetUserId = targetUserId,
                        onNavigateBack = { 
                            targetUserId = null
                            currentScreen = Screen.Home 
                        }
                    )
                }
            }
        }
    }
}
