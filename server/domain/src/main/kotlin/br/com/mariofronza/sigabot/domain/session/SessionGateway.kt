package br.com.mariofronza.sigabot.domain.session

import java.time.Instant
import java.util.UUID

interface SessionGateway {

    suspend fun save(token: RefreshToken)

    suspend fun findByHash(tokenHash: ByteArray): RefreshToken?

    suspend fun revokeFamily(familyId: UUID, now: Instant)
}
