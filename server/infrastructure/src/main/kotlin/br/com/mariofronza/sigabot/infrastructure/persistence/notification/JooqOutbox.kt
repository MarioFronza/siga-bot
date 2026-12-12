package br.com.mariofronza.sigabot.infrastructure.persistence.notification

import br.com.mariofronza.sigabot.domain.notification.OutboxMessage
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.persistence.inTransaction
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.OUTBOX
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.persistence.notNull
import br.com.mariofronza.sigabot.infrastructure.persistence.user.userKey
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.impl.DSL.currentOffsetDateTime
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

class JooqOutbox(
    private val dsl: DSLContext,
) : PushOutboxGateway {

    override suspend fun add(recipient: UserID, message: String): Unit = jdbc {
        dsl.insertInto(OUTBOX)
            .set(OUTBOX.USER_ID, userKey(recipient))
            .set(OUTBOX.MESSAGE, message)
            .execute()
    }

    override suspend fun claimPending(now: Instant, limit: Int, lease: Duration, maxAttempts: Int): List<OutboxMessage> = dsl.inTransaction { jdbc {
        val claimed = dsl.select(OUTBOX.ID, USERS.EXTERNAL_ID, OUTBOX.MESSAGE, OUTBOX.ATTEMPTS)
            .from(OUTBOX)
            .join(USERS).on(USERS.ID.eq(OUTBOX.USER_ID))
            .where(
                pendingBelow(maxAttempts),
                OUTBOX.NEXT_ATTEMPT_AT.le(now.utc()),
                OUTBOX.LOCKED_UNTIL.isNull.or(OUTBOX.LOCKED_UNTIL.lt(now.utc())),
            )
            .orderBy(OUTBOX.ID)
            .limit(limit)
            .forUpdate().of(OUTBOX).skipLocked()
            .fetch {
                OutboxMessage(
                    id = it.notNull(OUTBOX.ID),
                    recipient = UserID(it.notNull(USERS.EXTERNAL_ID)),
                    message = it.notNull(OUTBOX.MESSAGE),
                    attempts = it.notNull(OUTBOX.ATTEMPTS),
                )
            }
        if (claimed.isNotEmpty()) {
            dsl.update(OUTBOX)
                .set(OUTBOX.LOCKED_UNTIL, now.plus(lease).utc())
                .where(OUTBOX.ID.`in`(claimed.map(OutboxMessage::id)))
                .execute()
        }
        claimed
    } }

    override suspend fun delivered(id: Long): Unit = jdbc {
        dsl.update(OUTBOX)
            .set(OUTBOX.DELIVERED_AT, currentOffsetDateTime())
            .setNull(OUTBOX.LOCKED_UNTIL)
            .where(OUTBOX.ID.eq(id))
            .execute()
    }

    override suspend fun failed(id: Long, retryAt: Instant): Unit = jdbc {
        dsl.update(OUTBOX)
            .set(OUTBOX.ATTEMPTS, OUTBOX.ATTEMPTS.plus(1))
            .set(OUTBOX.NEXT_ATTEMPT_AT, retryAt.utc())
            .setNull(OUTBOX.LOCKED_UNTIL)
            .where(OUTBOX.ID.eq(id))
            .execute()
    }

    override suspend fun countPending(maxAttempts: Int): Long = jdbc { dsl.fetchCount(OUTBOX, pendingBelow(maxAttempts)).toLong() }

    private fun pendingBelow(maxAttempts: Int): Condition = OUTBOX.DELIVERED_AT.isNull.and(OUTBOX.ATTEMPTS.lt(maxAttempts))

    private fun Instant.utc(): OffsetDateTime = atOffset(ZoneOffset.UTC)
}
