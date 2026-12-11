package br.com.mariofronza.sigabot.infrastructure.api.security

import br.com.mariofronza.sigabot.application.identity.port.AccessTokenIssuer
import br.com.mariofronza.sigabot.domain.user.User

class JwtAccessTokenIssuer(
    private val jwtUtil: JWTUtil,
) : AccessTokenIssuer {

    override fun issue(user: User): String = jwtUtil.generateAccessToken(user)
}
