package xyz.liusui.anki.ui.login

import xyz.liusui.anki.base.MviEffect
import xyz.liusui.anki.base.MviIntent
import xyz.liusui.anki.base.MviState

class LoginContract {
    data class State(
        val isLoading: Boolean = false,
        val phone: String = "",
        val smsCode: String = "",
        val error: String? = null
    ) : MviState

    sealed interface Intent : MviIntent {
        data class UpdatePhone(val phone: String) : Intent
        data class UpdateSmsCode(val code: String) : Intent
        data object RequestSmsCode : Intent
        data object Login : Intent
    }

    sealed interface Effect : MviEffect {
        data object NavigateToHome : Effect
        data class ShowToast(val message: String) : Effect
    }
}
