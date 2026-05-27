package xyz.liusui.anki.webrtc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import java.util.concurrent.Executors

sealed class RtcIntentJvm {
    object Init : RtcIntentJvm()
    object CreateOffer : RtcIntentJvm()
    object CreateAnswer : RtcIntentJvm()
    data class SetRemoteDescription(val sdp: SdpModel) : RtcIntentJvm()
    data class AddIceCandidate(val candidate: IceCandidateModel) : RtcIntentJvm()
    data class ToggleAudio(val enabled: Boolean) : RtcIntentJvm()
    data class ToggleVideo(val enabled: Boolean) : RtcIntentJvm()
    object Dispose : RtcIntentJvm()
}

class WebRtcSessionJvm(
    private val targetUserId: String,
    private val isOffer: Boolean
) : WebRtcSession {

    // 核心规则：单线程调度器
    private val rtcDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(rtcDispatcher + SupervisorJob())
    
    // 核心规则：无限容量的 Channel
    private val channel = Channel<RtcIntentJvm>(Channel.UNLIMITED)

    private val _localVideoTrack = MutableStateFlow<Any?>(null)
    private val _remoteVideoTrack = MutableStateFlow<Any?>(null)
    private val _localSdp = MutableStateFlow<SdpModel?>(null)
    private val _localIceCandidates = MutableSharedFlow<IceCandidateModel>(extraBufferCapacity = 64)

    override val localVideoTrack: StateFlow<Any?> = _localVideoTrack.asStateFlow()
    override val remoteVideoTrack: StateFlow<Any?> = _remoteVideoTrack.asStateFlow()
    override val localSdp: StateFlow<SdpModel?> = _localSdp.asStateFlow()
    override val localIceCandidates: SharedFlow<IceCandidateModel> = _localIceCandidates.asSharedFlow()

    // 状态私有化，全靠消费者协程单线程串行处理
    private var isRemoteSdpSet = false
    private val pendingCandidates = mutableListOf<IceCandidateModel>()

    init {
        // 初始化消费者协程，永远在 rtcDispatcher 上循环读取
        scope.launch {
            for (intent in channel) {
                processIntent(intent)
            }
        }
        
        sendIntent(RtcIntentJvm.Init)
        if (isOffer) {
            sendIntent(RtcIntentJvm.CreateOffer)
        }
    }

    private fun processIntent(intent: RtcIntentJvm) {
        when (intent) {
            is RtcIntentJvm.Init -> handleInit()
            RtcIntentJvm.CreateOffer -> handleCreateOffer()
            RtcIntentJvm.CreateAnswer -> handleCreateAnswer()
            is RtcIntentJvm.SetRemoteDescription -> handleSetRemoteDescription(intent.sdp)
            is RtcIntentJvm.AddIceCandidate -> handleAddIceCandidate(intent.candidate)
            is RtcIntentJvm.ToggleAudio -> handleToggleAudio(intent.enabled)
            is RtcIntentJvm.ToggleVideo -> handleToggleVideo(intent.enabled)
            RtcIntentJvm.Dispose -> handleDispose()
        }
    }

    private fun handleInit() {
        // TODO: JVM 平台下依赖 dev.onvoid.webrtc 或自定义 JNI 库。此处为架构骨架占位
        println("WebRTC JVM: Initialized")
    }

    private fun handleCreateOffer() {
        // TODO: 调用 JVM WebRTC 库的 CreateOffer
        scope.launch {
            _localSdp.value = SdpModel(SdpType.Offer, "v=0\r\n... JVM Mock Offer ...")
        }
    }

    private fun handleCreateAnswer() {
        // TODO: 调用 JVM WebRTC 库的 CreateAnswer
        scope.launch {
            _localSdp.value = SdpModel(SdpType.Answer, "v=0\r\n... JVM Mock Answer ...")
        }
    }

    private fun handleSetRemoteDescription(sdpModel: SdpModel) {
        // 修复 ICE 时序错乱：模拟远端 SDP 设置成功后的回调
        scope.launch { // 回到 rtcDispatcher
            isRemoteSdpSet = true
            drainPendingCandidates()
            
            if (sdpModel.type == SdpType.Offer) {
                sendIntent(RtcIntentJvm.CreateAnswer)
            }
        }
    }

    private fun handleAddIceCandidate(candidate: IceCandidateModel) {
        // 修复 ICE 时序错乱：检查 isRemoteSdpSet
        if (!isRemoteSdpSet) {
            pendingCandidates.add(candidate)
        } else {
            // TODO: 调用 peerConnection.addIceCandidate(candidate)
            println("WebRTC JVM: Added ICE Candidate ${candidate.sdpMid}")
        }
    }

    private fun drainPendingCandidates() {
        pendingCandidates.forEach { candidate ->
            // TODO: 调用 peerConnection.addIceCandidate(candidate)
            println("WebRTC JVM: Drained ICE Candidate ${candidate.sdpMid}")
        }
        pendingCandidates.clear()
    }

    private fun handleToggleAudio(enabled: Boolean) {
        // TODO: 切换本地音频轨道
    }

    private fun handleToggleVideo(enabled: Boolean) {
        // TODO: 切换本地视频轨道
    }

    private fun handleDispose() {
        // 安全销毁：置空并关闭 channel 和 dispatcher
        pendingCandidates.clear()
        
        channel.close()
        rtcDispatcher.close()
        scope.cancel()
        println("WebRTC JVM: Disposed")
    }

    // 无阻塞暴露 API
    private fun sendIntent(intent: RtcIntentJvm) {
        channel.trySend(intent)
    }

    override fun setRemoteDescription(sdp: SdpModel) = sendIntent(RtcIntentJvm.SetRemoteDescription(sdp))
    override fun addIceCandidate(candidate: IceCandidateModel) = sendIntent(RtcIntentJvm.AddIceCandidate(candidate))
    override fun toggleAudio(enabled: Boolean) = sendIntent(RtcIntentJvm.ToggleAudio(enabled))
    override fun toggleVideo(enabled: Boolean) = sendIntent(RtcIntentJvm.ToggleVideo(enabled))
    override fun close() = sendIntent(RtcIntentJvm.Dispose)
}

actual class WebRtcManager {
    actual fun createSession(targetUserId: String, isOffer: Boolean): WebRtcSession {
        return WebRtcSessionJvm(targetUserId, isOffer)
    }
}

@Composable
actual fun WebrtcVideoSurface(videoTrack: Any?, modifier: Modifier) {
    // TODO: 使用 Swing Interop 嵌入 JVM Native 视频渲染器（如 dev.onvoid.webrtc.VideoTrack）
    Box(modifier = modifier) {
        BasicText("WebRTC Video Placeholder (JVM/Desktop)")
    }
}
