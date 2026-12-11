package br.com.mariofronza.sigabot.application.notification

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserID

class ListNotifications(private val notifications: NotificationGateway) {

    suspend operator fun invoke(recipient: UserID, query: SearchQuery): Pagination<Notification> =
        notifications.findByRecipient(recipient, query)
}
