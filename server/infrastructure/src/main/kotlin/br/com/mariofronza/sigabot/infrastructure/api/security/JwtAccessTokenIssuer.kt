package br.com.mariofronza.sigabot.infrastructure.api.security

import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.application.identity.port.AccessTokenIssuer

class JwtAccessTokenIssuer(
    private val jwtUtil: JWTUtil,
) : AccessTokenIssuer {

    override fun issue(user: User): String = jwtUtil.generateAccessToken(user)
}
