package br.com.mariofronza.sigabot.application.notification.create.direct

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Instant

data class NotifyStudentOutput(
    val id: NotificationID,
    val message: String,
    val kind: NotificationKind,
    val createdAt: Instant,
    val recipientId: UserID,
    val recipientName: String,
) {

    companion object {
        fun from(notification: Notification, recipient: User) = NotifyStudentOutput(
            notification.id,
            notification.message,
            notification.kind,
            notification.createdAt,
            recipient.id,
            recipient.fullName,
        )
    }
}
