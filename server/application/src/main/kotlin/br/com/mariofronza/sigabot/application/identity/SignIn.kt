package br.com.mariofronza.sigabot.application.identity

import arrow.core.raise.Raise
import arrow.core.raise.context.ensureNotNull
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.application.identity.port.PasswordHasher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.exceptions.SessionError
import br.com.mariofronza.sigabot.domain.user.Email

class SignIn(
    private val users: UserRepository,
    private val hasher: PasswordHasher,
    private val openSession: OpenSession,
) {

    context(_: Raise<SessionError>)
    suspend operator fun invoke(email: String, password: String): Session {
        val user = recover({ Email.parse(email.trim()) }) { _: String -> null }
            ?.let { users.findByEmail(it) }
            ?.takeIf { hasher.matches(password, it.passwordHash) }
        return openSession(ensureNotNull(user) { InvalidCredentials })
    }
}
