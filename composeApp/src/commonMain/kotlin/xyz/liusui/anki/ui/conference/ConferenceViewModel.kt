package xyz.liusui.anki.ui.conference

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import xyz.liusui.anki.network.WsMessage
import xyz.liusui.anki.repository.ChatRepository
import xyz.liusui.anki.ui.base.BaseViewModel
import xyz.liusui.anki.webrtc.WebRtcManager
import xyz.liusui.anki.webrtc.WebRtcSession
import xyz.liusui.anki.webrtc.SdpModel
import xyz.liusui.anki.webrtc.SdpType
import xyz.liusui.anki.webrtc.IceCandidateModel

class ConferenceViewModel(
    private val chatRepository: ChatRepository,
    private val webRtcManager: WebRtcManager
) : BaseViewModel<ConferenceContract.State, ConferenceContract.Intent, ConferenceContract.Effect>(
    ConferenceContract.State()
) {

    private var rtcSession: WebRtcSession? = null

    init {
        observeSignaling()
    }

    private fun observeSignaling() {
        viewModelScope.launch {
            chatRepository.getSignalingMessages().collectLatest { message ->
                when (message) {
                    is WsMessage.CallOffer -> {
                        updateState { copy(callState = ConferenceContract.CallState.Calling, targetUserId = message.senderUserId) }
                        setupRtcSession(message.senderUserId, isOffer = false)
                        rtcSession?.setRemoteDescription(SdpModel(SdpType.Offer, message.sdp))
                    }
                    is WsMessage.CallAnswer -> {
                        updateState { copy(callState = ConferenceContract.CallState.Connected) }
                        rtcSession?.setRemoteDescription(SdpModel(SdpType.Answer, message.sdp))
                    }
                    is WsMessage.IceCandidate -> {
                        rtcSession?.addIceCandidate(IceCandidateModel(message.sdp, message.sdpMid, message.sdpMLineIndex))
                    }
                    is WsMessage.CallEnd -> {
                        cleanUpSession()
                    }
                    else -> {}
                }
            }
        }
    }

    private fun setupRtcSession(targetUserId: String, isOffer: Boolean) {
        rtcSession = webRtcManager.createSession(targetUserId, isOffer)
        
        viewModelScope.launch {
            rtcSession?.localVideoTrack?.collectLatest { track ->
                updateState { copy(localVideoTrack = track) }
            }
        }
        viewModelScope.launch {
            rtcSession?.remoteVideoTrack?.collectLatest { track ->
                updateState { copy(remoteVideoTrack = track) }
            }
        }
        viewModelScope.launch {
            rtcSession?.localSdp?.collectLatest { sdp ->
                if (sdp != null) {
                    if (sdp.type == SdpType.Offer) {
                        chatRepository.sendSignalingMessage(WsMessage.CallOffer(targetUserId, sdp.sdp))
                    } else {
                        chatRepository.sendSignalingMessage(WsMessage.CallAnswer(targetUserId, sdp.sdp))
                    }
                }
            }
        }
        viewModelScope.launch {
            rtcSession?.localIceCandidates?.collectLatest { candidate ->
                chatRepository.sendSignalingMessage(WsMessage.IceCandidate(targetUserId, candidate.sdp, candidate.sdpMid, candidate.sdpMLineIndex))
            }
        }
    }

    override fun handleIntent(intent: ConferenceContract.Intent) {
        when (intent) {
            is ConferenceContract.Intent.StartCall -> startCall(intent.userId)
            ConferenceContract.Intent.AcceptCall -> acceptCall()
            ConferenceContract.Intent.RejectCall -> rejectCall()
            ConferenceContract.Intent.ToggleMic -> toggleMic()
            ConferenceContract.Intent.ToggleCamera -> toggleCamera()
            ConferenceContract.Intent.HangUp -> hangUp()
        }
    }

    private fun startCall(userId: String) {
        updateState { copy(callState = ConferenceContract.CallState.Calling, targetUserId = userId) }
        setupRtcSession(userId, isOffer = true)
    }

    private fun acceptCall() {
        updateState { copy(callState = ConferenceContract.CallState.Connected) }
    }

    private fun rejectCall() {
        hangUp()
    }

    private fun toggleMic() {
        updateState { copy(isMicMuted = !isMicMuted) }
        rtcSession?.toggleAudio(!currentState.isMicMuted)
    }

    private fun toggleCamera() {
        updateState { copy(isCameraOff = !isCameraOff) }
        rtcSession?.toggleVideo(!currentState.isCameraOff)
    }

    private fun hangUp() {
        val target = currentState.targetUserId ?: return
        viewModelScope.launch {
            chatRepository.sendSignalingMessage(WsMessage.CallEnd(target))
            cleanUpSession()
        }
    }

    private fun cleanUpSession() {
        rtcSession?.close()
        rtcSession = null
        updateState { copy(callState = ConferenceContract.CallState.Ended, localVideoTrack = null, remoteVideoTrack = null) }
        sendEffect(ConferenceContract.Effect.NavigateToMain)
    }
}
