package xyz.liusui.anki

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import xyz.liusui.anki.db.DatabaseDriverFactory
import xyz.liusui.anki.webrtc.WebRtcManager

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        App(DatabaseDriverFactory(), WebRtcManager())
    }
}