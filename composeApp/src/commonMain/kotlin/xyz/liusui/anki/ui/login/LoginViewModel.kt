package xyz.liusui.anki.ui.login

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.ui.base.BaseViewModel

class LoginViewModel(private val authRepository: AuthRepository) : BaseViewModel<LoginContract.State, LoginContract.Intent, LoginContract.Effect>(
    LoginContract.State()
) {
    override fun handleIntent(intent: LoginContract.Intent) {
        when (intent) {
            is LoginContract.Intent.UpdatePhone -> updateState { copy(phone = intent.phone) }
            is LoginContract.Intent.UpdateSmsCode -> updateState { copy(smsCode = intent.code) }
            LoginContract.Intent.RequestSmsCode -> requestSmsCode()
            LoginContract.Intent.Login -> login()
        }
    }

    private fun requestSmsCode() {
        // Logic to request SMS code via repository
    }

    private fun login() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            try {
                val response = authRepository.login(currentState.phone, currentState.smsCode)
                // Save token and user in a secure way (e.g. DataStore)
                updateState { copy(isLoading = false) }
                sendEffect(LoginContract.Effect.NavigateToHome)
            } catch (e: Exception) {
                updateState { copy(isLoading = false, error = e.message) }
                sendEffect(LoginContract.Effect.ShowToast("Login failed: ${e.message}"))
            }
        }
    }
}
