package br.com.mariofronza.sigabot.infrastructure.passwordreset

import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Smtp
import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties

class SmtpPasswordResetMailer(private val smtp: Smtp, private val publicUrl: String) : PasswordResetMailer {

    private val session: Session = Session.getInstance(
        Properties().apply {
            put("mail.smtp.host", smtp.host)
            put("mail.smtp.port", smtp.port.toString())
            put("mail.smtp.auth", (smtp.username != null).toString())
            put(if (smtp.port == IMPLICIT_TLS_PORT) "mail.smtp.ssl.enable" else "mail.smtp.starttls.required", "true")
            put("mail.smtp.connectiontimeout", TIMEOUT_MILLIS.toString())
            put("mail.smtp.timeout", TIMEOUT_MILLIS.toString())
            put("mail.smtp.writetimeout", TIMEOUT_MILLIS.toString())
        },
        smtp.username?.let { username ->
            object : Authenticator() {
                override fun getPasswordAuthentication() = PasswordAuthentication(username, smtp.password.orEmpty())
            }
        },
    )

    override suspend fun send(to: Email, token: String) = withContext(Dispatchers.IO) {
        val message = MimeMessage(session).apply {
            setFrom(InternetAddress(smtp.from))
            setRecipient(Message.RecipientType.TO, InternetAddress(to.value))
            setSubject("Redefinir sua senha", Charsets.UTF_8.name())
            setText(body("${publicUrl.trimEnd('/')}/reset-password?token=$token"), Charsets.UTF_8.name())
        }
        Transport.send(message)
    }

    private fun body(link: String) = """
        |Recebemos um pedido para redefinir a senha da sua conta.
        |
        |Abra o link abaixo em até 30 minutos para escolher uma nova senha:
        |$link
        |
        |Se não foi você, ignore este e-mail. Sua senha continua a mesma.
    """.trimMargin()

    private companion object {
        const val IMPLICIT_TLS_PORT = 465
        const val TIMEOUT_MILLIS = 10_000
    }
}
