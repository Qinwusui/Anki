package xyz.liusui.anki.service

import xyz.liusui.anki.model.User
import xyz.liusui.anki.model.UserStatus
import kotlin.test.*

class TokenServiceTest {

    private val tokenService = TokenService("mysecret", "xyz.liusui.anki", "ankichat-users")

    @Test
    fun `generateToken should create a non-empty string`() {
        val user = User("1", "Sui", status = UserStatus.Online)
        val token = tokenService.generateToken(user)
        assertTrue(token.isNotEmpty())
    }
}
