package xyz.liusui.anki.ui.conference

import xyz.liusui.anki.base.MviEffect
import xyz.liusui.anki.base.MviIntent
import xyz.liusui.anki.base.MviState

class ConferenceContract {
    data class State(
        val callState: CallState = CallState.Idle,
        val targetUserId: String? = null,
        val localVideoTrack: Any? = null,
        val remoteVideoTrack: Any? = null,
        val isMicMuted: Boolean = false,
        val isCameraOff: Boolean = false,
        val error: String? = null
    ) : MviState

    enum class CallState {
        Idle, Calling, Connected, Ended
    }

    sealed interface Intent : MviIntent {
        data class StartCall(val userId: String) : Intent
        data object AcceptCall : Intent
        data object RejectCall : Intent
        data object ToggleMic : Intent
        data object ToggleCamera : Intent
        data object HangUp : Intent
    }

    sealed interface Effect : MviEffect {
        data object NavigateToMain : Effect
        data class ShowToast(val message: String) : Effect
    }
}
