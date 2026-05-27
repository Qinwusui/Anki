package xyz.liusui.anki

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import xyz.liusui.anki.db.DatabaseDriverFactory
import xyz.liusui.anki.webrtc.WebRtcManager

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "AnkiChat",
    ) {
        App(DatabaseDriverFactory(), WebRtcManager())
    }
}