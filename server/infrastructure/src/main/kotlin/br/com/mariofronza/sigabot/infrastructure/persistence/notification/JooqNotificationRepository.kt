package br.com.mariofronza.sigabot.infrastructure.persistence.notification

import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.NOTIFICATIONS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.persistence.notNull
import br.com.mariofronza.sigabot.infrastructure.persistence.user.userKey
import org.jooq.DSLContext
import org.jooq.impl.DSL.inline
import org.jooq.impl.DSL.select

class JooqNotificationRepository(
    private val dsl: DSLContext,
) : NotificationRepository {

    override suspend fun findByRecipient(recipient: UserID, query: SearchQuery): Pagination<Notification> = jdbc {
        val ofUser = NOTIFICATIONS.USER_ID.eq(userKey(recipient))
        val notifications = dsl.selectFrom(NOTIFICATIONS)
            .where(ofUser)
            .orderBy(NOTIFICATIONS.CREATED_AT.desc(), NOTIFICATIONS.ID.desc())
            .limit(query.perPage)
            .offset(query.offset)
            .fetch {
                Notification(
                    id = NotificationID(it.notNull(NOTIFICATIONS.ID)),
                    recipient = recipient,
                    message = it.message,
                    kind = NotificationKind.valueOf(it.kind),
                    createdAt = it.notNull(NOTIFICATIONS.CREATED_AT).toInstant(),
                )
            }
        Pagination(query.page, query.perPage, dsl.fetchCount(NOTIFICATIONS, ofUser).toLong(), notifications)
    }

    override suspend fun create(recipient: UserID, message: String, kind: NotificationKind): Notification = jdbc {
        val saved = dsl.insertInto(NOTIFICATIONS)
            .set(NOTIFICATIONS.USER_ID, userKey(recipient))
            .set(NOTIFICATIONS.MESSAGE, message)
            .set(NOTIFICATIONS.KIND, kind.name)
            .returning(NOTIFICATIONS.ID, NOTIFICATIONS.CREATED_AT)
            .fetchSingle()
        Notification(NotificationID(saved.notNull(NOTIFICATIONS.ID)), recipient, message, kind, saved.notNull(NOTIFICATIONS.CREATED_AT).toInstant())
    }

    override suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind): Unit = jdbc {
        dsl.insertInto(NOTIFICATIONS, NOTIFICATIONS.USER_ID, NOTIFICATIONS.MESSAGE, NOTIFICATIONS.KIND)
            .select(select(USERS.ID, inline(message), inline(kind.name)).from(USERS).where(USERS.ACTIVE.isTrue))
            .execute()
    }
}
