package br.com.mariofronza.sigabot.application.notification.port

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserID

interface NotificationRepository {

    suspend fun findByRecipient(recipient: UserID, query: SearchQuery): Pagination<Notification>

    suspend fun create(recipient: UserID, message: String, kind: NotificationKind): Notification

    suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind)
}
