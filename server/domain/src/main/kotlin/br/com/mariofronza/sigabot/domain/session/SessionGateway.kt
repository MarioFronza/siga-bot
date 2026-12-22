package br.com.mariofronza.sigabot.domain.session

import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Instant
import java.util.UUID

interface SessionGateway {

    suspend fun save(token: RefreshToken)

    suspend fun findByHash(tokenHash: ByteArray): RefreshToken?

    suspend fun revokeFamily(familyId: UUID, now: Instant)

    suspend fun revokeAllOf(userId: UserID, now: Instant)
}
