package br.com.mariofronza.sigabot.application.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.error.InvalidInput
import br.com.mariofronza.sigabot.domain.error.UserError
import br.com.mariofronza.sigabot.domain.error.UserNotFound
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.application.notification.port.Outbox
import br.com.mariofronza.sigabot.application.shared.TransactionRunner

class NotifyStudent(
    private val users: UserRepository,
    private val notifications: NotificationRepository,
    private val outbox: Outbox,
    private val transaction: TransactionRunner,
) {

    data class Sent(val notification: Notification, val recipient: User)

    context(_: Raise<InvalidInput>, missing: Raise<UserError>)
    suspend operator fun invoke(recipient: UserId, message: String): Sent {
        announcement(message)
        val student = users.findById(recipient) ?: missing.raise(UserNotFound(recipient))
        val notification = transaction.inTransaction {
            outbox.add(student.id, message)
            notifications.save(Notification(recipient = student.id, message = message, kind = NotificationKind.ANNOUNCEMENT))
        }
        return Sent(notification, student)
    }
}
