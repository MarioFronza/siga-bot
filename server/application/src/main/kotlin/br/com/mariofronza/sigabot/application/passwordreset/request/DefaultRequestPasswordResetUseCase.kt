package br.com.mariofronza.sigabot.application.passwordreset.request

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordReset
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class DefaultRequestPasswordResetUseCase(
    private val users: UserGateway,
    private val resets: PasswordResetGateway,
    private val mailer: PasswordResetMailer,
    private val clock: Clock,
) : RequestPasswordResetUseCase() {

    override suspend fun execute(input: RequestPasswordResetCommand) {
        val email = recover({ Email.parse(input.email.trim()) }) { _: String -> null } ?: return
        val user = users.findByEmail(email) ?: return
        val (reset, token) = PasswordReset.issue(user.id, clock.instant())
        resets.save(reset)
        mailer.send(user.email, token)
    }
}
