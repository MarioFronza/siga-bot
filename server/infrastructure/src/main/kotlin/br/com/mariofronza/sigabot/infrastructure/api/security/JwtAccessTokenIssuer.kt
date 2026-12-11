package br.com.mariofronza.sigabot.infrastructure.api.security

import br.com.mariofronza.sigabot.entity.user.User
import br.com.mariofronza.sigabot.usecases.identity.port.AccessTokenIssuer

class JwtAccessTokenIssuer(
    private val jwtUtil: JWTUtil,
) : AccessTokenIssuer {

    override fun issue(user: User): String = jwtUtil.generateAccessToken(user)
}
