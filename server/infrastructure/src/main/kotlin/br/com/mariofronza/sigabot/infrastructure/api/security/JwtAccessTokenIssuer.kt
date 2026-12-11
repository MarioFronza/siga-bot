package br.com.mariofronza.sigabot.infrastructure.api.security

import br.com.mariofronza.sigabot.domain.session.AccessTokenGateway
import br.com.mariofronza.sigabot.domain.user.User

class JwtAccessTokenIssuer(
    private val jwtUtil: JWTUtil,
) : AccessTokenGateway {

    override fun issue(user: User): String = jwtUtil.generateAccessToken(user)
}
