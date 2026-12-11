package br.com.mariofronza.sigabot.domain.notification

import br.com.mariofronza.sigabot.domain.user.UserId
import java.time.Instant

data class Notification(
    val id: Long? = null,
    val recipient: UserId,
    val message: String,
    val kind: NotificationKind,
    val createdAt: Instant? = null,
)
