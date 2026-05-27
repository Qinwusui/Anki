package xyz.liusui.anki.webrtc

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.*
import java.util.concurrent.Executors

object EglBaseProvider {
    val eglBase: EglBase by lazy { EglBase.create() }
}

sealed class RtcIntent {
    data class Init(val context: Context) : RtcIntent()
    object CreateOffer : RtcIntent()
    object CreateAnswer : RtcIntent()
    data class SetRemoteDescription(val sdp: SdpModel) : RtcIntent()
    data class AddIceCandidate(val candidate: IceCandidateModel) : RtcIntent()
    data class ToggleAudio(val enabled: Boolean) : RtcIntent()
    data class ToggleVideo(val enabled: Boolean) : RtcIntent()
    object Dispose : RtcIntent()
}

class WebRtcSessionAndroid(
    private val context: Context,
    private val targetUserId: String,
    private val isOffer: Boolean
) : WebRtcSession {

    private val rtcDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(rtcDispatcher + SupervisorJob())
    private val channel = Channel<RtcIntent>(Channel.UNLIMITED)

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    private val _localSdp = MutableStateFlow<SdpModel?>(null)
    private val _localIceCandidates = MutableSharedFlow<IceCandidateModel>(extraBufferCapacity = 64)

    override val localVideoTrack: StateFlow<Any?> = _localVideoTrack.asStateFlow()
    override val remoteVideoTrack: StateFlow<Any?> = _remoteVideoTrack.asStateFlow()
    override val localSdp: StateFlow<SdpModel?> = _localSdp.asStateFlow()
    override val localIceCandidates: SharedFlow<IceCandidateModel> = _localIceCandidates.asSharedFlow()

    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var nativeLocalAudioTrack: AudioTrack? = null
    private var nativeLocalVideoTrack: VideoTrack? = null
    private var videoCapturer: VideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    
    private var isRemoteSdpSet = false
    private val pendingCandidates = mutableListOf<IceCandidate>()

    init {
        scope.launch {
            for (intent in channel) {
                processIntent(intent)
            }
        }
        sendIntent(RtcIntent.Init(context))
        if (isOffer) {
            sendIntent(RtcIntent.CreateOffer)
        }
    }

    private fun processIntent(intent: RtcIntent) {
        when (intent) {
            is RtcIntent.Init -> handleInit(intent.context)
            RtcIntent.CreateOffer -> handleCreateOffer()
            RtcIntent.CreateAnswer -> handleCreateAnswer()
            is RtcIntent.SetRemoteDescription -> handleSetRemoteDescription(intent.sdp)
            is RtcIntent.AddIceCandidate -> handleAddIceCandidate(intent.candidate)
            is RtcIntent.ToggleAudio -> handleToggleAudio(intent.enabled)
            is RtcIntent.ToggleVideo -> handleToggleVideo(intent.enabled)
            RtcIntent.Dispose -> handleDispose()
        }
    }

    private fun handleInit(context: Context) {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context)
                .setEnableInternalTracer(true)
                .createInitializationOptions()
        )
        
        val options = PeerConnectionFactory.Options()
        val defaultVideoEncoderFactory = DefaultVideoEncoderFactory(
            EglBaseProvider.eglBase.eglBaseContext, true, true
        )
        val defaultVideoDecoderFactory = DefaultVideoDecoderFactory(
            EglBaseProvider.eglBase.eglBaseContext
        )

        peerConnectionFactory = PeerConnectionFactory.builder()
            .setOptions(options)
            .setVideoEncoderFactory(defaultVideoEncoderFactory)
            .setVideoDecoderFactory(defaultVideoDecoderFactory)
            .createPeerConnectionFactory()
        
        val rtcConfig = PeerConnection.RTCConfiguration(
            listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        )
        
        peerConnection = peerConnectionFactory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {}
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
            
            override fun onIceCandidate(candidate: IceCandidate) {
                scope.launch {
                    _localIceCandidates.emit(IceCandidateModel(candidate.sdp, candidate.sdpMid, candidate.sdpMLineIndex))
                }
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            
            override fun onAddStream(stream: MediaStream) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    _remoteVideoTrack.value = track
                }
            }
        })

        val audioSource = peerConnectionFactory?.createAudioSource(MediaConstraints())
        nativeLocalAudioTrack = peerConnectionFactory?.createAudioTrack("ARDAMSa0", audioSource)
        
        val enumerator = Camera2Enumerator(context)
        val deviceNames = enumerator.deviceNames
        val frontCamera = deviceNames.firstOrNull { enumerator.isFrontFacing(it) } ?: deviceNames.firstOrNull()
        
        if (frontCamera != null) {
            videoCapturer = enumerator.createCapturer(frontCamera, null)
            surfaceTextureHelper = SurfaceTextureHelper.create("CaptureThread", EglBaseProvider.eglBase.eglBaseContext)
            val videoSource = peerConnectionFactory?.createVideoSource(videoCapturer!!.isScreencast)
            videoCapturer?.initialize(surfaceTextureHelper, context, videoSource?.capturerObserver)
            videoCapturer?.startCapture(1280, 720, 30)
            
            nativeLocalVideoTrack = peerConnectionFactory?.createVideoTrack("ARDAMSv0", videoSource)
            _localVideoTrack.value = nativeLocalVideoTrack
        }

        nativeLocalAudioTrack?.let { peerConnection?.addTrack(it, listOf("ARDAMS")) }
        nativeLocalVideoTrack?.let { peerConnection?.addTrack(it, listOf("ARDAMS")) }
    }

    private fun handleCreateOffer() {
        val constraints = MediaConstraints()
        peerConnection?.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription) {
                peerConnection?.setLocalDescription(this, sdp)
                scope.launch {
                    _localSdp.value = SdpModel(SdpType.Offer, sdp.description)
                }
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(error: String?) {}
            override fun onSetFailure(error: String?) {}
        }, constraints)
    }

    private fun handleCreateAnswer() {
        val constraints = MediaConstraints()
        peerConnection?.createAnswer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription) {
                peerConnection?.setLocalDescription(this, sdp)
                scope.launch {
                    _localSdp.value = SdpModel(SdpType.Answer, sdp.description)
                }
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(error: String?) {}
            override fun onSetFailure(error: String?) {}
        }, constraints)
    }

    private fun handleSetRemoteDescription(sdpModel: SdpModel) {
        val type = if (sdpModel.type == SdpType.Offer) SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER
        val sdp = SessionDescription(type, sdpModel.sdp)
        
        peerConnection?.setRemoteDescription(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription?) {}
            
            override fun onSetSuccess() {
                scope.launch {
                    isRemoteSdpSet = true
                    drainPendingCandidates()
                    
                    if (sdpModel.type == SdpType.Offer) {
                        sendIntent(RtcIntent.CreateAnswer)
                    }
                }
            }
            
            override fun onCreateFailure(error: String?) {}
            override fun onSetFailure(error: String?) {}
        }, sdp)
    }

    private fun handleAddIceCandidate(candidateModel: IceCandidateModel) {
        val candidate = IceCandidate(candidateModel.sdpMid, candidateModel.sdpMLineIndex, candidateModel.sdp)
        if (!isRemoteSdpSet) {
            pendingCandidates.add(candidate)
        } else {
            peerConnection?.addIceCandidate(candidate)
        }
    }

    private fun drainPendingCandidates() {
        pendingCandidates.forEach { candidate ->
            peerConnection?.addIceCandidate(candidate)
        }
        pendingCandidates.clear()
    }

    private fun handleToggleAudio(enabled: Boolean) {
        nativeLocalAudioTrack?.setEnabled(enabled)
    }

    private fun handleToggleVideo(enabled: Boolean) {
        nativeLocalVideoTrack?.setEnabled(enabled)
    }

    private fun handleDispose() {
        videoCapturer?.stopCapture()
        videoCapturer?.dispose()
        videoCapturer = null

        surfaceTextureHelper?.dispose()
        surfaceTextureHelper = null

        nativeLocalAudioTrack?.dispose()
        nativeLocalAudioTrack = null
        nativeLocalVideoTrack?.dispose()
        nativeLocalVideoTrack = null

        peerConnection?.dispose()
        peerConnection = null
        
        peerConnectionFactory?.dispose()
        peerConnectionFactory = null
        
        pendingCandidates.clear()
        
        channel.close()
        rtcDispatcher.close()
        scope.cancel()
    }

    private fun sendIntent(intent: RtcIntent) {
        channel.trySend(intent)
    }

    override fun setRemoteDescription(sdp: SdpModel) = sendIntent(RtcIntent.SetRemoteDescription(sdp))
    override fun addIceCandidate(candidate: IceCandidateModel) = sendIntent(RtcIntent.AddIceCandidate(candidate))
    override fun toggleAudio(enabled: Boolean) = sendIntent(RtcIntent.ToggleAudio(enabled))
    override fun toggleVideo(enabled: Boolean) = sendIntent(RtcIntent.ToggleVideo(enabled))
    override fun close() = sendIntent(RtcIntent.Dispose)
}

actual class WebRtcManager(private val context: Context) {
    actual fun createSession(targetUserId: String, isOffer: Boolean): WebRtcSession {
        return WebRtcSessionAndroid(context, targetUserId, isOffer)
    }
}

@Composable
actual fun WebrtcVideoSurface(videoTrack: Any?, modifier: Modifier) {
    var renderer by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
    
    AndroidView(
        factory = { context ->
            SurfaceViewRenderer(context).apply {
                init(EglBaseProvider.eglBase.eglBaseContext, null)
                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                setEnableHardwareScaler(true)
                renderer = this
            }
        },
        onRelease = { view ->
            view.release()
        },
        modifier = modifier
    )

    DisposableEffect(videoTrack, renderer) {
        val track = videoTrack as? VideoTrack
        if (track != null && renderer != null) {
            track.addSink(renderer)
        }
        onDispose {
            track?.removeSink(renderer)
        }
    }
}
