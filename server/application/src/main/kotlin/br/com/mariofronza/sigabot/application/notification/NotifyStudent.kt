package br.com.mariofronza.sigabot.application.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.NotificationValidator
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserID

class NotifyStudent(
    private val users: UserGateway,
    private val notifications: NotificationGateway,
    private val outbox: PushOutboxGateway,
    private val transaction: TransactionRunner,
) {

    data class Sent(val notification: Notification, val recipient: User)

    context(_: Raise<InvalidInput>, missing: Raise<UserError>)
    suspend operator fun invoke(recipient: UserID, message: String): Sent {
        InvalidInput.validate(NotificationValidator(message))
        val student = users.findById(recipient) ?: missing.raise(UserNotFound(recipient))
        val notification = transaction.inTransaction {
            outbox.add(student.id, message)
            notifications.create(student.id, message, NotificationKind.ANNOUNCEMENT)
        }
        return Sent(notification, student)
    }
}
