package br.com.mariofronza.sigabot.application.notification.port

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.shared.Page
import br.com.mariofronza.sigabot.application.shared.PageRequest

interface NotificationRepository {

    suspend fun findByRecipient(recipient: UserId, request: PageRequest): Page<Notification>

    suspend fun save(notification: Notification): Notification

    suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind)
}
