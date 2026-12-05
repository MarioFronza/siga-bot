package br.com.mariofronza.sigabot.usecases.notification.port

import br.com.mariofronza.sigabot.entity.notification.Notification
import br.com.mariofronza.sigabot.entity.notification.NotificationKind
import br.com.mariofronza.sigabot.entity.user.UserId
import br.com.mariofronza.sigabot.usecases.shared.Page
import br.com.mariofronza.sigabot.usecases.shared.PageRequest

interface NotificationRepository {

    suspend fun findByRecipient(recipient: UserId, request: PageRequest): Page<Notification>

    suspend fun save(notification: Notification): Notification

    suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind)
}
