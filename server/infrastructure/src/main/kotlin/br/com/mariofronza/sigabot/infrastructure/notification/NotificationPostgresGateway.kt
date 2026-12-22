package br.com.mariofronza.sigabot.infrastructure.notification

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.NOTIFICATIONS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.persistence.notNull
import br.com.mariofronza.sigabot.infrastructure.user.userKey
import org.jooq.DSLContext
import org.jooq.impl.DSL.inline
import org.jooq.impl.DSL.select

class NotificationPostgresGateway(
    private val dsl: DSLContext,
) : NotificationGateway {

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
                    period = it.periodYear?.let { year -> AcademicPeriod(year, it.notNull(NOTIFICATIONS.PERIOD_TERM)) },
                )
            }
        Pagination(query.page, query.perPage, dsl.fetchCount(NOTIFICATIONS, ofUser).toLong(), notifications)
    }

    override suspend fun create(recipient: UserID, message: String, kind: NotificationKind, period: AcademicPeriod?): Notification = jdbc {
        val saved = dsl.insertInto(NOTIFICATIONS)
            .set(NOTIFICATIONS.USER_ID, userKey(recipient))
            .set(NOTIFICATIONS.MESSAGE, message)
            .set(NOTIFICATIONS.KIND, kind.name)
            .set(NOTIFICATIONS.PERIOD_YEAR, period?.year)
            .set(NOTIFICATIONS.PERIOD_TERM, period?.term)
            .returning(NOTIFICATIONS.ID, NOTIFICATIONS.CREATED_AT)
            .fetchSingle()
        Notification(NotificationID(saved.notNull(NOTIFICATIONS.ID)), recipient, message, kind, saved.notNull(NOTIFICATIONS.CREATED_AT).toInstant(), period)
    }

    override suspend fun saveForEveryActiveUser(message: String, kind: NotificationKind): Unit = jdbc {
        dsl.insertInto(NOTIFICATIONS, NOTIFICATIONS.USER_ID, NOTIFICATIONS.MESSAGE, NOTIFICATIONS.KIND)
            .select(select(USERS.ID, inline(message), inline(kind.name)).from(USERS).where(USERS.ACTIVE.isTrue))
            .execute()
    }
}
