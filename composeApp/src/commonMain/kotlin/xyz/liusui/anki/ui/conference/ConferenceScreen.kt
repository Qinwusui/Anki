package xyz.liusui.anki.ui.conference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

import xyz.liusui.anki.webrtc.WebrtcVideoSurface

@Composable
fun ConferenceScreen(
    targetUserId: String?,
    onNavigateBack: () -> Unit,
    viewModel: ConferenceViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(targetUserId) {
        if (targetUserId != null) {
            viewModel.handleIntent(ConferenceContract.Intent.StartCall(targetUserId))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                ConferenceContract.Effect.NavigateToMain -> onNavigateBack()
                else -> {}
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.DarkGray)) {
        // Video Renderers Placeholder
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                if (state.remoteVideoTrack != null) {
                    WebrtcVideoSurface(
                        videoTrack = state.remoteVideoTrack, 
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Remote Video", color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Gray)) {
                if (state.localVideoTrack != null) {
                    WebrtcVideoSurface(
                        videoTrack = state.localVideoTrack, 
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Local Video", color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
        }

        // Controls
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
        ) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                IconButton(onClick = { viewModel.handleIntent(ConferenceContract.Intent.ToggleMic) }) {
                    Icon(
                        if (state.isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mic"
                    )
                }
                IconButton(onClick = { viewModel.handleIntent(ConferenceContract.Intent.ToggleCamera) }) {
                    Icon(
                        if (state.isCameraOff) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        contentDescription = "Camera"
                    )
                }
                FloatingActionButton(
                    onClick = { viewModel.handleIntent(ConferenceContract.Intent.HangUp) },
                    containerColor = MaterialTheme.colorScheme.error
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "Hang up")
                }
            }
        }

        if (state.callState == ConferenceContract.CallState.Calling) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))) {
                Text(
                    "Calling ${state.targetUserId}...",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
