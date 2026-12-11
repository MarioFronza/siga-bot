package br.com.mariofronza.sigabot.application.identity.port

import br.com.mariofronza.sigabot.domain.session.RefreshToken
import java.time.Instant
import java.util.UUID

interface RefreshTokenRepository {

    suspend fun save(token: RefreshToken)

    suspend fun findByHash(tokenHash: ByteArray): RefreshToken?

    suspend fun revokeFamily(familyId: UUID, now: Instant)
}
