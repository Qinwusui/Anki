package xyz.liusui.anki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

import xyz.liusui.anki.db.DatabaseDriverFactory
import xyz.liusui.anki.webrtc.WebRtcManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            App(DatabaseDriverFactory(this), WebRtcManager(this))
        }
    }
}
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}