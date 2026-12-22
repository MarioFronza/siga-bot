package br.com.mariofronza.sigabot.infrastructure.passwordreset

import br.com.mariofronza.sigabot.domain.passwordreset.PasswordReset
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetID
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.PASSWORD_RESETS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.user.userKey
import org.jooq.DSLContext
import org.jooq.impl.DSL.excluded
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

class PasswordResetPostgresGateway(
    private val dsl: DSLContext,
) : PasswordResetGateway {

    override suspend fun save(reset: PasswordReset): Unit = jdbc {
        dsl.insertInto(PASSWORD_RESETS)
            .set(PASSWORD_RESETS.ID, reset.id.value)
            .set(PASSWORD_RESETS.USER_ID, userKey(reset.userId))
            .set(PASSWORD_RESETS.TOKEN_HASH, reset.tokenHash)
            .set(PASSWORD_RESETS.EXPIRES_AT, reset.expiresAt.utc())
            .set(PASSWORD_RESETS.USED_AT, reset.usedAt?.utc())
            .onConflict(PASSWORD_RESETS.ID)
            .doUpdate().set(PASSWORD_RESETS.USED_AT, excluded(PASSWORD_RESETS.USED_AT))
            .execute()
    }

    override suspend fun findByHash(tokenHash: ByteArray): PasswordReset? = jdbc {
        dsl.select(PASSWORD_RESETS, USERS.EXTERNAL_ID)
            .from(PASSWORD_RESETS)
            .join(USERS).on(USERS.ID.eq(PASSWORD_RESETS.USER_ID))
            .where(PASSWORD_RESETS.TOKEN_HASH.eq(tokenHash))
            .fetchOne { (reset, externalId) ->
                PasswordReset(
                    id = PasswordResetID(reset.id),
                    userId = UserID(checkNotNull(externalId) { "users.external_id is NOT NULL in the schema" }),
                    tokenHash = reset.tokenHash,
                    expiresAt = reset.expiresAt.toInstant(),
                    usedAt = reset.usedAt?.toInstant(),
                )
            }
    }

    private fun Instant.utc(): OffsetDateTime = atOffset(ZoneOffset.UTC)
}
