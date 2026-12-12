package br.com.mariofronza.sigabot.infrastructure.configuration.security

import br.com.mariofronza.sigabot.domain.user.User
import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.DecodedJWT
import java.util.Date

class JWTUtil(secret: String) {

    init {
        require(secret.toByteArray().size >= MIN_SECRET_BYTES) { "jwt.secret must have at least $MIN_SECRET_BYTES bytes" }
    }

    private val algorithm = Algorithm.HMAC256(secret.toByteArray())

    val accessTokenVerifier: JWTVerifier = JWT.require(algorithm).withClaim(TOKEN_TYPE, ACCESS).build()

    fun generateAccessToken(user: User): String = JWT.create()
        .withSubject(user.email.value)
        .withExpiresAt(Date(System.currentTimeMillis() + ACCESS_TOKEN_LIFETIME_MILLIS))
        .withIssuer(ISSUER)
        .withClaim("roles", user.roles.map { it.name })
        .withClaim(TOKEN_TYPE, ACCESS)
        .sign(algorithm)

    fun decodeAccessToken(token: String): DecodedJWT = accessTokenVerifier.verify(token)

    companion object {
        const val TOKEN_TYPE = "type"
        const val ACCESS = "access"
        const val ISSUER = "siga-bot"
        const val MIN_SECRET_BYTES = 32
        private const val ACCESS_TOKEN_LIFETIME_MILLIS = 10 * 60 * 1000L
    }
}
