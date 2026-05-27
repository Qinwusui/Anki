package xyz.liusui.anki.ui.contact

import xyz.liusui.anki.base.MviEffect
import xyz.liusui.anki.base.MviIntent
import xyz.liusui.anki.base.MviState
import xyz.liusui.anki.model.User

class ContactContract {
    data class State(
        val contacts: List<User> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    ) : MviState

    sealed interface Intent : MviIntent {
        data object LoadContacts : Intent
        data class AddContact(val userId: String) : Intent
    }

    sealed interface Effect : MviEffect {
        data class ShowToast(val message: String) : Effect
    }
}
