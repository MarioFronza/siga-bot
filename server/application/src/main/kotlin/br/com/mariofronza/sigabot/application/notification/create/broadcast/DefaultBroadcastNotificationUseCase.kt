package br.com.mariofronza.sigabot.application.notification.create.broadcast

import arrow.core.raise.either
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.NotificationValidator
import br.com.mariofronza.sigabot.domain.notification.PushGateway

class DefaultBroadcastNotificationUseCase(
    private val notifications: NotificationGateway,
    private val push: PushGateway,
) : BroadcastNotificationUseCase() {

    override suspend fun execute(input: BroadcastNotificationCommand) = either {
        InvalidInput.validate(NotificationValidator(input.message))
        notifications.saveForEveryActiveUser(input.message, NotificationKind.ANNOUNCEMENT)
        push.sendToAll(input.message)
    }
}
