package xyz.liusui.anki.webrtc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.browser.window
import org.w3c.dom.mediacapture.MediaStream
import org.w3c.dom.rtc.*

sealed class RtcIntentJs {
    object Init : RtcIntentJs()
    object CreateOffer : RtcIntentJs()
    object CreateAnswer : RtcIntentJs()
    data class SetRemoteDescription(val sdp: SdpModel) : RtcIntentJs()
    data class AddIceCandidate(val candidate: IceCandidateModel) : RtcIntentJs()
    data class ToggleAudio(val enabled: Boolean) : RtcIntentJs()
    data class ToggleVideo(val enabled: Boolean) : RtcIntentJs()
    object Dispose : RtcIntentJs()
}

class WebRtcSessionJs(
    private val targetUserId: String,
    private val isOffer: Boolean
) : WebRtcSession {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val channel = Channel<RtcIntentJs>(Channel.UNLIMITED)

    private val _localVideoTrack = MutableStateFlow<Any?>(null)
    private val _remoteVideoTrack = MutableStateFlow<Any?>(null)
    private val _localSdp = MutableStateFlow<SdpModel?>(null)
    private val _localIceCandidates = MutableSharedFlow<IceCandidateModel>(extraBufferCapacity = 64)

    override val localVideoTrack: StateFlow<Any?> = _localVideoTrack.asStateFlow()
    override val remoteVideoTrack: StateFlow<Any?> = _remoteVideoTrack.asStateFlow()
    override val localSdp: StateFlow<SdpModel?> = _localSdp.asStateFlow()
    override val localIceCandidates: SharedFlow<IceCandidateModel> = _localIceCandidates.asSharedFlow()

    private var peerConnection: RTCPeerConnection? = null
    private var localStream: MediaStream? = null
    private var isRemoteSdpSet = false
    private val pendingCandidates = mutableListOf<IceCandidateModel>()

    init {
        scope.launch {
            for (intent in channel) {
                processIntent(intent)
            }
        }
        sendIntent(RtcIntentJs.Init)
    }

    private fun processIntent(intent: RtcIntentJs) {
        when (intent) {
            is RtcIntentJs.Init -> handleInit()
            RtcIntentJs.CreateOffer -> handleCreateOffer()
            RtcIntentJs.CreateAnswer -> handleCreateAnswer()
            is RtcIntentJs.SetRemoteDescription -> handleSetRemoteDescription(intent.sdp)
            is RtcIntentJs.AddIceCandidate -> handleAddIceCandidate(intent.candidate)
            is RtcIntentJs.ToggleAudio -> handleToggleAudio(intent.enabled)
            is RtcIntentJs.ToggleVideo -> handleToggleVideo(intent.enabled)
            RtcIntentJs.Dispose -> handleDispose()
        }
    }

    private fun handleInit() {
        val config = RTCConfiguration()
        config.iceServers = arrayOf(RTCIceServer().apply { urls = arrayOf("stun:stun.l.google.com:19302") })
        
        val pc = RTCPeerConnection(config)
        peerConnection = pc
        
        pc.onicecandidate = { event ->
            val iceEvent = event.unsafeCast<RTCPeerConnectionIceEvent>()
            iceEvent.candidate?.let { candidate ->
                scope.launch {
                    _localIceCandidates.emit(IceCandidateModel(
                        candidate.candidate, 
                        candidate.sdpMid ?: "", 
                        candidate.sdpMLineIndex?.toInt() ?: 0
                    ))
                }
            }
        }
        
        pc.ontrack = { event ->
            val trackEvent = event.unsafeCast<RTCTrackEvent>()
            if (trackEvent.streams.isNotEmpty()) {
                _remoteVideoTrack.value = trackEvent.streams[0]
            }
        }

        val constraints = js("{video: true, audio: true}")
        window.navigator.mediaDevices.getUserMedia(constraints).then({ stream ->
            localStream = stream
            _localVideoTrack.value = stream
            stream.getTracks().forEach { track ->
                pc.addTrack(track, stream)
            }
            if (isOffer) {
                sendIntent(RtcIntentJs.CreateOffer)
            }
        }, { error ->
            println("Error accessing media devices: $error")
        })
    }

    private fun handleCreateOffer() {
        peerConnection?.createOffer()?.then({ sessionDescription ->
            peerConnection?.setLocalDescription(sessionDescription)?.then({
                _localSdp.value = SdpModel(SdpType.Offer, sessionDescription.sdp)
            })
        })
    }

    private fun handleCreateAnswer() {
        peerConnection?.createAnswer()?.then({ sessionDescription ->
            peerConnection?.setLocalDescription(sessionDescription)?.then({
                _localSdp.value = SdpModel(SdpType.Answer, sessionDescription.sdp)
            })
        })
    }

    private fun handleSetRemoteDescription(sdpModel: SdpModel) {
        val type = if (sdpModel.type == SdpType.Offer) RTCSdpType.OFFER else RTCSdpType.ANSWER
        val sessionDescriptionInit = RTCSessionDescriptionInit(type = type, sdp = sdpModel.sdp)
        
        peerConnection?.setRemoteDescription(RTCSessionDescription(sessionDescriptionInit))?.then({
            isRemoteSdpSet = true
            drainPendingCandidates()
            if (sdpModel.type == SdpType.Offer) {
                sendIntent(RtcIntentJs.CreateAnswer)
            }
        })
    }

    private fun handleAddIceCandidate(candidate: IceCandidateModel) {
        if (!isRemoteSdpSet) {
            pendingCandidates.add(candidate)
        } else {
            val candidateInit = RTCIceCandidateInit(
                candidate = candidate.sdp,
                sdpMid = candidate.sdpMid,
                sdpMLineIndex = candidate.sdpMLineIndex.toShort()
            )
            peerConnection?.addIceCandidate(RTCIceCandidate(candidateInit))
        }
    }

    private fun drainPendingCandidates() {
        pendingCandidates.forEach { candidate ->
            val candidateInit = RTCIceCandidateInit(
                candidate = candidate.sdp,
                sdpMid = candidate.sdpMid,
                sdpMLineIndex = candidate.sdpMLineIndex.toShort()
            )
            peerConnection?.addIceCandidate(RTCIceCandidate(candidateInit))
        }
        pendingCandidates.clear()
    }

    private fun handleToggleAudio(enabled: Boolean) {
        localStream?.getAudioTracks()?.forEach { it.enabled = enabled }
    }

    private fun handleToggleVideo(enabled: Boolean) {
        localStream?.getVideoTracks()?.forEach { it.enabled = enabled }
    }

    private fun handleDispose() {
        localStream?.getTracks()?.forEach { it.stop() }
        peerConnection?.close()
        pendingCandidates.clear()
        channel.close()
        scope.cancel()
    }

    private fun sendIntent(intent: RtcIntentJs) {
        channel.trySend(intent)
    }

    override fun setRemoteDescription(sdp: SdpModel) = sendIntent(RtcIntentJs.SetRemoteDescription(sdp))
    override fun addIceCandidate(candidate: IceCandidateModel) = sendIntent(RtcIntentJs.AddIceCandidate(candidate))
    override fun toggleAudio(enabled: Boolean) = sendIntent(RtcIntentJs.ToggleAudio(enabled))
    override fun toggleVideo(enabled: Boolean) = sendIntent(RtcIntentJs.ToggleVideo(enabled))
    override fun close() = sendIntent(RtcIntentJs.Dispose)
}

actual class WebRtcManager {
    actual fun createSession(targetUserId: String, isOffer: Boolean): WebRtcSession {
        return WebRtcSessionJs(targetUserId, isOffer)
    }
}

@Composable
actual fun WebrtcVideoSurface(videoTrack: Any?, modifier: Modifier) {
    val stream = videoTrack as? MediaStream
    if (stream != null) {
        // Since we are using Compose for Web (Skia/Canvas), we need to overlay a <video> element
        // or draw frames to canvas. Overlaying is easier for performance.
        // For simplicity in this demo, we will use a side effect to create a video element 
        // and append it to the body, then position it.
        // In a real app, you'd use a more robust way to sync with Compose layout.
        
        DisposableEffect(stream) {
            val videoElement = window.document.createElement("video").unsafeCast<org.w3c.dom.HTMLVideoElement>()
            videoElement.srcObject = stream
            videoElement.autoplay = true
            videoElement.playsInline = true
            videoElement.style.apply {
                position = "absolute"
                zIndex = "100"
                backgroundColor = "black"
                // For demonstration, we'll just put it at the top left.
                // In actual implementation, we should use modifier to get coordinates.
            }
            window.document.body?.appendChild(videoElement)
            
            onDispose {
                window.document.body?.removeChild(videoElement)
            }
        }
    }

    Box(modifier = modifier) {
        BasicText(if (stream != null) "Streaming..." else "No Video")
    }
}

