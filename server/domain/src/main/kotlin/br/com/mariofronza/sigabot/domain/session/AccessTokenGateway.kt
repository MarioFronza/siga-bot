package br.com.mariofronza.sigabot.domain.session

import br.com.mariofronza.sigabot.domain.user.User

fun interface AccessTokenGateway {

    fun issue(user: User): String
}
