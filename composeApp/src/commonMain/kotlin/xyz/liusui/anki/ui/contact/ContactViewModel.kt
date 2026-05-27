package xyz.liusui.anki.ui.contact

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import xyz.liusui.anki.ui.base.BaseViewModel

class ContactViewModel : BaseViewModel<ContactContract.State, ContactContract.Intent, ContactContract.Effect>(
    ContactContract.State()
) {
    init {
        handleIntent(ContactContract.Intent.LoadContacts)
    }

    override fun handleIntent(intent: ContactContract.Intent) {
        when (intent) {
            ContactContract.Intent.LoadContacts -> loadContacts()
            is ContactContract.Intent.AddContact -> {} // TODO
        }
    }

    private fun loadContacts() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            delay(500)
            val mockContacts = listOf(
                User("1", "Alice", status = UserStatus.Online),
                User("2", "Bob", status = UserStatus.Offline),
                User("3", "Charlie", status = UserStatus.Away)
            )
            updateState { copy(contacts = mockContacts, isLoading = false) }
        }
    }
}
