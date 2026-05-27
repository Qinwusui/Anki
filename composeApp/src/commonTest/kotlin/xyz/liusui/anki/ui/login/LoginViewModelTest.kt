package xyz.liusui.anki.ui.login

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import xyz.liusui.anki.network.AuthResponse
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private lateinit var viewModel: LoginViewModel
    private val authRepository: AuthRepository = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LoginViewModel(authRepository)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest {
        assertEquals(LoginContract.State(), viewModel.uiState.value)
    }

    @Test
    fun `UpdatePhone intent updates state`() = runTest {
        viewModel.handleIntent(LoginContract.Intent.UpdatePhone("123456789"))
        assertEquals("123456789", viewModel.uiState.value.phone)
    }

    @Test
    fun `Login success updates state and sends effect`() = runTest {
        val mockUser = User("1", "Sui", status = UserStatus.Online)
        coEvery { authRepository.login(any(), any()) } returns AuthResponse("token", mockUser)

        viewModel.handleIntent(LoginContract.Intent.UpdatePhone("123"))
        viewModel.handleIntent(LoginContract.Intent.UpdateSmsCode("456"))
        
        viewModel.effect.test {
            viewModel.handleIntent(LoginContract.Intent.Login)
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(LoginContract.Effect.NavigateToHome, awaitItem())
        }
    }

    @Test
    fun `Login failure updates state with error`() = runTest {
        coEvery { authRepository.login(any(), any()) } throws Exception("Network error")

        viewModel.handleIntent(LoginContract.Intent.UpdatePhone("123"))
        viewModel.handleIntent(LoginContract.Intent.UpdateSmsCode("456"))

        viewModel.handleIntent(LoginContract.Intent.Login)
        
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Network error", viewModel.uiState.value.error)
    }
}
