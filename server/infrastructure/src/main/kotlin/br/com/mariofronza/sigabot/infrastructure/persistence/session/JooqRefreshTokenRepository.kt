package br.com.mariofronza.sigabot.infrastructure.persistence.session

import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.REFRESH_TOKENS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.persistence.user.userKey
import br.com.mariofronza.sigabot.application.identity.port.RefreshTokenRepository
import org.jooq.DSLContext
import org.jooq.impl.DSL.excluded
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class JooqRefreshTokenRepository(
    private val dsl: DSLContext,
) : RefreshTokenRepository {

    override suspend fun save(token: RefreshToken): Unit = jdbc {
        dsl.insertInto(REFRESH_TOKENS)
            .set(REFRESH_TOKENS.ID, token.id)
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
                    id = token.id,
                    userId = UserId(checkNotNull(externalId) { "users.external_id is NOT NULL in the schema" }),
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

    private fun Instant.utc(): OffsetDateTime = atOffset(ZoneOffset.UTC)
}
