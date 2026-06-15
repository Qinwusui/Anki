package xyz.liusui.anki.service

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import xyz.liusui.anki.model.User
import java.util.*

class TokenService(
    private val secret: String,
    private val issuer: String,
    private val audience: String
) {
    val verifier = JWT
        .require(Algorithm.HMAC256(secret))
        .withAudience(audience)
        .withIssuer(issuer)
        .build()

    fun generateToken(user: User): String {
        return JWT.create()
            .withAudience(audience)
            .withIssuer(issuer)
            .withClaim("userId", user.id)
            .withExpiresAt(Date(System.currentTimeMillis() + 3600000 * 24)) // 24 hours
            .sign(Algorithm.HMAC256(secret))
    }
}
