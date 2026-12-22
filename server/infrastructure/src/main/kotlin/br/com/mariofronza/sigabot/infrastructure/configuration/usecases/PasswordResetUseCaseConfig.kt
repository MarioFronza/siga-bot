package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.passwordreset.request.DefaultRequestPasswordResetUseCase
import br.com.mariofronza.sigabot.application.passwordreset.reset.DefaultResetPasswordUseCase
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class PasswordResetUseCaseConfig(
    resets: PasswordResetGateway,
    users: UserGateway,
    sessions: SessionGateway,
    passwordHasher: PasswordHasher,
    mailer: PasswordResetMailer,
    transaction: TransactionRunner,
    clock: Clock,
) {
    val requestPasswordReset = DefaultRequestPasswordResetUseCase(users, resets, mailer, clock)
    val resetPassword = DefaultResetPasswordUseCase(resets, users, sessions, passwordHasher, transaction, clock)
}
