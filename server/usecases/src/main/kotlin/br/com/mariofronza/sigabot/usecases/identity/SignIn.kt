package br.com.mariofronza.sigabot.usecases.identity

import br.com.mariofronza.sigabot.entity.session.InvalidCredentialsException
import br.com.mariofronza.sigabot.entity.user.Email
import br.com.mariofronza.sigabot.usecases.identity.port.PasswordHasher
import br.com.mariofronza.sigabot.usecases.identity.port.UserRepository

class SignIn(
    private val users: UserRepository,
    private val hasher: PasswordHasher,
    private val openSession: OpenSession,
) {

    suspend operator fun invoke(email: String, password: String): Session {
        val user = runCatching { Email.of(email) }.getOrNull()?.let { users.findByEmail(it) }
            ?.takeIf { hasher.matches(password, it.passwordHash) }
            ?: throw InvalidCredentialsException()
        return openSession(user)
    }
}
