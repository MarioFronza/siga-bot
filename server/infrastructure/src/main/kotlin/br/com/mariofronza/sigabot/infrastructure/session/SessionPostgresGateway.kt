package br.com.mariofronza.sigabot.infrastructure.session

import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.session.SessionID
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.REFRESH_TOKENS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.user.userKey
import org.jooq.DSLContext
import org.jooq.impl.DSL.excluded
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class SessionPostgresGateway(
    private val dsl: DSLContext,
) : SessionGateway {

    override suspend fun save(token: RefreshToken): Unit = jdbc {
        dsl.insertInto(REFRESH_TOKENS)
            .set(REFRESH_TOKENS.ID, token.id.value)
            .set(REFRESH_TOKENS.USER_ID, userKey(token.userId))
            .set(REFRESH_TOKENS.FAMILY_ID, token.familyId)
            .set(REFRESH_TOKENS.TOKEN_HASH, token.tokenHash)
            .set(REFRESH_TOKENS.EXPIRES_AT, token.expiresAt.utc())
            .set(REFRESH_TOKENS.REVOKED_AT, token.revokedAt?.utc())
            .onConflict(REFRESH_TOKENS.ID)
            .doUpdate().set(REFRESH_TOKENS.REVOKED_AT, excluded(REFRESH_TOKENS.REVOKED_AT))
            .execute()
    }

    override suspend fun findByHash(tokenHash: ByteArray): RefreshToken? = jdbc {
        dsl.select(REFRESH_TOKENS, USERS.EXTERNAL_ID)
            .from(REFRESH_TOKENS)
            .join(USERS).on(USERS.ID.eq(REFRESH_TOKENS.USER_ID))
            .where(REFRESH_TOKENS.TOKEN_HASH.eq(tokenHash))
            .fetchOne { (token, externalId) ->
                RefreshToken(
                    id = SessionID(token.id),
                    userId = UserID(checkNotNull(externalId) { "users.external_id is NOT NULL in the schema" }),
                    familyId = token.familyId,
                    tokenHash = token.tokenHash,
                    expiresAt = token.expiresAt.toInstant(),
                    revokedAt = token.revokedAt?.toInstant(),
                )
            }
    }

    override suspend fun revokeFamily(familyId: UUID, now: Instant): Unit = jdbc {
        dsl.update(REFRESH_TOKENS)
            .set(REFRESH_TOKENS.REVOKED_AT, now.utc())
            .where(REFRESH_TOKENS.FAMILY_ID.eq(familyId).and(REFRESH_TOKENS.REVOKED_AT.isNull))
            .execute()
    }

    override suspend fun revokeAllOf(userId: UserID, now: Instant): Unit = jdbc {
        dsl.update(REFRESH_TOKENS)
            .set(REFRESH_TOKENS.REVOKED_AT, now.utc())
            .where(REFRESH_TOKENS.USER_ID.eq(userKey(userId)).and(REFRESH_TOKENS.REVOKED_AT.isNull))
            .execute()
    }

    private fun Instant.utc(): OffsetDateTime = atOffset(ZoneOffset.UTC)
}
