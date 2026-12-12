package br.com.mariofronza.sigabot.application.session.create

import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway

class DefaultCreateSessionUseCase(
    private val users: UserGateway,
    private val hasher: PasswordHasher,
    private val issuer: SessionIssuer,
) : CreateSessionUseCase() {

    override suspend fun execute(input: CreateSessionCommand) = either {
        val user = recover({ Email.parse(input.email.trim()) }) { _: String -> null }
            ?.let { users.findByEmail(it) }
            ?.takeIf { hasher.matches(input.password, it.passwordHash) }
        CreateSessionOutput.from(issuer.issue(ensureNotNull(user) { InvalidCredentials }))
    }
}
