package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import java.time.Instant

data class NotificationListOutput(
    val id: NotificationID,
    val message: String,
    val kind: NotificationKind,
    val createdAt: Instant,
    val period: AcademicPeriod? = null,
) {

    companion object {
        fun from(notification: Notification) =
            NotificationListOutput(notification.id, notification.message, notification.kind, notification.createdAt, notification.period)
    }
}
