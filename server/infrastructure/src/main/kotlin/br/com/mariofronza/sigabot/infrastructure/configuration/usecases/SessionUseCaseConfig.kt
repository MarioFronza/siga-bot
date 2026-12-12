package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.session.create.DefaultCreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.DefaultRefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.DefaultRevokeSessionUseCase
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.session.AccessTokenGateway
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class SessionUseCaseConfig(
    sessions: SessionGateway,
    users: UserGateway,
    passwordHasher: PasswordHasher,
    accessTokens: AccessTokenGateway,
    transaction: TransactionRunner,
    clock: Clock,
) {
    private val issuer = SessionIssuer(sessions, accessTokens, clock)
    val createSession = DefaultCreateSessionUseCase(users, passwordHasher, issuer)
    val refreshSession = DefaultRefreshSessionUseCase(sessions, users, issuer, transaction, clock)
    val revokeSession = DefaultRevokeSessionUseCase(sessions, clock)
}
