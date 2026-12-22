package br.com.mariofronza.sigabot.application.passwordreset.reset

import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.ResetLinkExpired
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordReset
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetGateway
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.NewPasswordValidator
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class DefaultResetPasswordUseCase(
    private val resets: PasswordResetGateway,
    private val users: UserGateway,
    private val sessions: SessionGateway,
    private val hasher: PasswordHasher,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : ResetPasswordUseCase() {

    override suspend fun execute(input: ResetPasswordCommand) = either {
        InvalidInput.validate(NewPasswordValidator(input.password))
        val now = clock.instant()
        val reset = ensureNotNull(resets.findByHash(PasswordReset.hash(input.token))?.takeIf { it.isUsableAt(now) }) { ResetLinkExpired }
        val user = ensureNotNull(users.findById(reset.userId)) { ResetLinkExpired }
        val passwordHash = hasher.hash(input.password)
        transaction.inTransaction {
            resets.save(reset.use(now))
            users.save(user.changePassword(passwordHash))
            sessions.revokeAllOf(user.id, now)
        }
    }
}
