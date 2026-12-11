package br.com.mariofronza.sigabot.infrastructure.persistence.notification

import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.user.userKey
import br.com.mariofronza.sigabot.infrastructure.persistence.notNull
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import org.jooq.impl.DSL.inline
import org.jooq.impl.DSL.select
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.NOTIFICATIONS
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import org.jooq.DSLContext
import br.com.mariofronza.sigabot.application.shared.Page
import br.com.mariofronza.sigabot.application.shared.PageRequest

class JooqNotificationRepository(
    private val dsl: DSLContext,
) : NotificationRepository {

    override suspend fun findByRecipient(recipient: UserId, request: PageRequest): Page<Notification> = jdbc {
        val ofUser = NOTIFICATIONS.USER_ID.eq(userKey(recipient))
        val notifications = dsl.selectFrom(NOTIFICATIONS)
            .where(ofUser)
            .orderBy(NOTIFICATIONS.CREATED_AT.desc(), NOTIFICATIONS.ID.desc())
            .limit(request.size)
            .offset(request.offset)
            .fetch {
                Notification(
                    id = it.id,
                    recipient = recipient,
                    message = it.message,
                    kind = NotificationKind.valueOf(it.kind),
                    createdAt = it.notNull(NOTIFICATIONS.CREATED_AT).toInstant(),
                )
            }
        Page(notifications, request, dsl.fetchCount(NOTIFICATIONS, ofUser).toLong())
    }

    override suspend fun save(notification: Notification): Notification = jdbc {
        val saved = dsl.insertInto(NOTIFICATIONS)
            .set(NOTIFICATIONS.USER_ID, userKey(notification.recipient))
            .set(NOTIFICATIONS.MESSAGE, notification.message)
            .set(NOTIFICATIONS.KIND, notification.kind.name)
            .returning(NOTIFICATIONS.ID, NOTIFICATIONS.CREATED_AT)
            .fetchSingle()
        notification.copy(id = saved.id, createdAt = saved.notNull(NOTIFICATIONS.CREATED_AT).toInstant())
    }

    override suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind): Unit = jdbc {
        dsl.insertInto(NOTIFICATIONS, NOTIFICATIONS.USER_ID, NOTIFICATIONS.MESSAGE, NOTIFICATIONS.KIND)
            .select(select(USERS.ID, inline(message), inline(kind.name)).from(USERS).where(USERS.ACTIVE.isTrue))
            .execute()
    }
}
