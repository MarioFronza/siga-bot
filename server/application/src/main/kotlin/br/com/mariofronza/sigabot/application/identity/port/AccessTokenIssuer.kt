package br.com.mariofronza.sigabot.application.identity.port

import br.com.mariofronza.sigabot.domain.user.User

fun interface AccessTokenIssuer {

    fun issue(user: User): String
}
