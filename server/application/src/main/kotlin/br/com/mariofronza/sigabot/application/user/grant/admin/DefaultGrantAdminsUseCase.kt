package br.com.mariofronza.sigabot.application.user.grant.admin

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserGateway
import org.slf4j.LoggerFactory

class DefaultGrantAdminsUseCase(
    private val users: UserGateway,
    private val adminEmails: Set<Email>,
) : GrantAdminsUseCase() {

    override suspend fun execute() = GrantAdminsOutput(
        adminEmails.count { email ->
            val user = users.findByEmail(email)?.takeUnless { Role.ADMIN in it.roles } ?: return@count false
            users.save(user.grant(Role.ADMIN))
            logger.info("Granted ADMIN to user {}", user.id)
            true
        },
    )

    companion object {
        private val logger = LoggerFactory.getLogger(DefaultGrantAdminsUseCase::class.java)
    }
}
