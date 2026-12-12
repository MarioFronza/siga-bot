package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.domain.notification.NotificationGateway

class DefaultListNotificationsUseCase(private val notifications: NotificationGateway) : ListNotificationsUseCase() {

    override suspend fun execute(input: ListNotificationsCommand) =
        notifications.findByRecipient(input.recipientId, input.query).map(NotificationListOutput::from)
}
