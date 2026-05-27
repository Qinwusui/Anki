package xyz.liusui.anki.webrtc

import kotlinx.serialization.Serializable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Serializable
data class SdpModel(
    val type: SdpType,
    val sdp: String
)

@Serializable
enum class SdpType {
    Offer, Answer
}

@Serializable
data class IceCandidateModel(
    val sdp: String,
    val sdpMid: String,
    val sdpMLineIndex: Int
)

interface WebRtcSession {
    val localVideoTrack: StateFlow<Any?>
    val remoteVideoTrack: StateFlow<Any?>
    val localSdp: StateFlow<SdpModel?>
    val localIceCandidates: SharedFlow<IceCandidateModel>

    fun setRemoteDescription(sdp: SdpModel)
    fun addIceCandidate(candidate: IceCandidateModel)
    fun toggleAudio(enabled: Boolean)
    fun toggleVideo(enabled: Boolean)
    fun close()
}

expect class WebRtcManager {
    fun createSession(targetUserId: String, isOffer: Boolean): WebRtcSession
}

@Composable
expect fun WebrtcVideoSurface(videoTrack: Any?, modifier: Modifier = Modifier)
