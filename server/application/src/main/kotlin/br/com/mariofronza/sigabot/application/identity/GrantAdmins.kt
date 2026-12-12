package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import org.slf4j.LoggerFactory

class GrantAdmins(
    private val users: UserRepository,
    private val adminEmails: Set<Email>,
) {

    suspend operator fun invoke(): Int = adminEmails.count { email ->
        val user = users.findByEmail(email)?.takeUnless { Role.ADMIN in it.roles } ?: return@count false
        users.save(user.grant(Role.ADMIN))
        logger.info("Granted ADMIN to user {}", user.id)
        true
    }

    companion object {
        private val logger = LoggerFactory.getLogger(GrantAdmins::class.java)
    }
}
