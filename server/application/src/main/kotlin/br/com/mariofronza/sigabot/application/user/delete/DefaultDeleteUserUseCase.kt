package br.com.mariofronza.sigabot.application.user.delete

import arrow.core.raise.either
import arrow.core.raise.ensure
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.exceptions.WrongPassword
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway

class DefaultDeleteUserUseCase(
    private val users: UserGateway,
    private val hasher: PasswordHasher,
) : DeleteUserUseCase() {

    override suspend fun execute(input: DeleteUserCommand) = either {
        val user = users.findById(input.userId) ?: raise(UserNotFound(input.userId))
        ensure(hasher.matches(input.password, user.passwordHash)) { WrongPassword }
        users.delete(user.id)
    }
}
