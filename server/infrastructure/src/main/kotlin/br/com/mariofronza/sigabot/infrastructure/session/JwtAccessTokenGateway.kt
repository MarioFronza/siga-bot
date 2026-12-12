package br.com.mariofronza.sigabot.infrastructure.session

import br.com.mariofronza.sigabot.domain.session.AccessTokenGateway
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil

class JwtAccessTokenGateway(
    private val jwtUtil: JWTUtil,
) : AccessTokenGateway {

    override fun issue(user: User): String = jwtUtil.generateAccessToken(user)
}
