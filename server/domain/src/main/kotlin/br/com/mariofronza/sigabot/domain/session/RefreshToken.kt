package br.com.mariofronza.sigabot.domain.session

import br.com.mariofronza.sigabot.domain.AggregateRoot
import br.com.mariofronza.sigabot.domain.user.UserID
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

class RefreshToken(
    override val id: SessionID,
    val userId: UserID,
    val familyId: UUID,
    val tokenHash: ByteArray,
    val expiresAt: Instant,
    val revokedAt: Instant? = null,
) : AggregateRoot<SessionID>() {

    val isRevoked: Boolean get() = revokedAt != null

    fun isUsableAt(now: Instant) = !isRevoked && now.isBefore(expiresAt)

    fun revoke(now: Instant) = RefreshToken(id, userId, familyId, tokenHash, expiresAt, revokedAt ?: now)

    companion object {
        private const val TOKEN_BYTES = 32
        private val random = SecureRandom()
        private val encoder = Base64.getUrlEncoder().withoutPadding()

        fun issue(userId: UserID, familyId: UUID?, now: Instant, ttl: Duration): Pair<RefreshToken, String> {
            val raw = encoder.encodeToString(ByteArray(TOKEN_BYTES).also(random::nextBytes))
            val token = RefreshToken(SessionID.generate(), userId, familyId ?: UUID.randomUUID(), hash(raw), now.plus(ttl))
            return token to raw
        }

        fun hash(raw: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    }
}
