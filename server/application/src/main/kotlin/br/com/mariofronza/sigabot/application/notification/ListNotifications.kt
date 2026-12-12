package br.com.mariofronza.sigabot.application.notification

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.application.shared.Page
import br.com.mariofronza.sigabot.application.shared.PageRequest

class ListNotifications(private val notifications: NotificationRepository) {

    suspend operator fun invoke(recipient: UserId, request: PageRequest): Page<Notification> =
        notifications.findByRecipient(recipient, request)
}
