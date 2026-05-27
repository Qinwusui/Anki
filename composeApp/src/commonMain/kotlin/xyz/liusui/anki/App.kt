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

            Crossfade(targetState = currentScreen) { screen ->
                when (screen) {
                    Screen.Login -> LoginScreen(
                        onNavigateToHome = { currentScreen = Screen.Home }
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
