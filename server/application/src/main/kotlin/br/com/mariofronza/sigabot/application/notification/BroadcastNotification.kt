package br.com.mariofronza.sigabot.application.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.error.InvalidInput
import br.com.mariofronza.sigabot.domain.error.NotificationError
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.application.notification.port.PushSender

class BroadcastNotification(
    private val notifications: NotificationRepository,
    private val pushSender: PushSender,
) {

    context(_: Raise<InvalidInput>, _: Raise<NotificationError>)
    suspend operator fun invoke(message: String) {
        announcement(message)
        notifications.saveForEveryActiveUser(message, NotificationKind.ANNOUNCEMENT)
        pushSender.sendToAll(message)
    }
}
