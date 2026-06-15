package xyz.liusui.anki.ui.settings

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.ui.base.BaseViewModel

class SettingsViewModel(
    private val authRepository: AuthRepository
) : BaseViewModel<SettingsContract.State, SettingsContract.Intent, SettingsContract.Effect>(
    SettingsContract.State()
) {
    init {
        handleIntent(SettingsContract.Intent.LoadProfile)
    }

    override fun handleIntent(intent: SettingsContract.Intent) {
        when (intent) {
            SettingsContract.Intent.LoadProfile -> loadProfile()
            is SettingsContract.Intent.UpdateNickname -> {} // TODO
            SettingsContract.Intent.Logout -> {
                authRepository.clearToken()
                sendEffect(SettingsContract.Effect.NavigateToLogin)
            }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            delay(300)
            updateState {
                copy(
                    currentUser = User("me", "Sui", status = UserStatus.Online),
                    isLoading = false
                )
            }
        }
    }
}
