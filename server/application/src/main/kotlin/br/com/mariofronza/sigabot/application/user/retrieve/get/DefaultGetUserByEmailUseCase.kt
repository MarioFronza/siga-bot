package br.com.mariofronza.sigabot.application.user.retrieve.get

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.UserGateway

class DefaultGetUserByEmailUseCase(private val users: UserGateway) : GetUserByEmailUseCase() {

    override suspend fun execute(input: String): UserOutput? =
        runCatching { Email.of(input) }.getOrNull()?.let { users.findByEmail(it) }?.let(UserOutput::from)
}
