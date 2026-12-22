package br.com.mariofronza.sigabot.infrastructure.passwordreset

import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.user.Email
import org.slf4j.LoggerFactory

/** Stands in while SMTP_HOST is unset: the request still answers 202, and no email leaves the server. */
object UnconfiguredPasswordResetMailer : PasswordResetMailer {

    private val logger = LoggerFactory.getLogger(UnconfiguredPasswordResetMailer::class.java)

    override suspend fun send(to: Email, token: String) {
        logger.warn("A password reset was requested, but SMTP_HOST is not set, so no email was sent")
    }
}
