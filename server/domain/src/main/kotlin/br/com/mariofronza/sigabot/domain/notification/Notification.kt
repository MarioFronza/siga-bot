package br.com.mariofronza.sigabot.domain.notification

import br.com.mariofronza.sigabot.domain.AggregateRoot
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Instant

data class Notification(
    override val id: NotificationID,
    val recipient: UserID,
    val message: String,
    val kind: NotificationKind,
    val createdAt: Instant,
    val period: AcademicPeriod? = null,
) : AggregateRoot<NotificationID>()
