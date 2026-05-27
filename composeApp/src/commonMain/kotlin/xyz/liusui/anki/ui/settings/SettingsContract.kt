package xyz.liusui.anki.ui.settings

import xyz.liusui.anki.base.MviEffect
import xyz.liusui.anki.base.MviIntent
import xyz.liusui.anki.base.MviState
import xyz.liusui.anki.model.User

class SettingsContract {
    data class State(
        val currentUser: User? = null,
        val isDarkMode: Boolean = false,
        val isLoading: Boolean = false
    ) : MviState

    sealed interface Intent : MviIntent {
        data object LoadProfile : Intent
        data class UpdateNickname(val nickname: String) : Intent
        data object Logout : Intent
    }

    sealed interface Effect : MviEffect {
        data object NavigateToLogin : Effect
    }
}
