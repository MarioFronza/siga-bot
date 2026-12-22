package br.com.mariofronza.sigabot.domain.passwordreset

import br.com.mariofronza.sigabot.domain.user.Email

fun interface PasswordResetMailer {

    suspend fun send(to: Email, token: String)
}
