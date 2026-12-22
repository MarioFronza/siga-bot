package br.com.mariofronza.sigabot.infrastructure.notification.presenters

import br.com.mariofronza.sigabot.api.Notification as NotificationResponse
import br.com.mariofronza.sigabot.api.NotificationKind as NotificationKindResponse
import br.com.mariofronza.sigabot.api.SentNotification
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentOutput
import br.com.mariofronza.sigabot.application.notification.retrieve.list.NotificationListOutput
import kotlin.time.toKotlinInstant

fun NotificationListOutput.toApi() = NotificationResponse(
    id = id.value,
    message = message,
    kind = NotificationKindResponse.valueOf(kind.name),
    createdAt = createdAt.toKotlinInstant(),
    term = period?.let { Term(it.year, it.term) },
)

fun NotifyStudentOutput.toApi() = SentNotification(
    id = id.value,
    message = message,
    kind = NotificationKindResponse.valueOf(kind.name),
    createdAt = createdAt.toKotlinInstant(),
    recipient = SentNotification.Recipient(recipientId.toString(), recipientName),
)
