package br.com.mariofronza.sigabot.domain.passwordreset

import br.com.mariofronza.sigabot.domain.AggregateRoot
import br.com.mariofronza.sigabot.domain.user.UserID
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64

class PasswordReset(
    override val id: PasswordResetID,
    val userId: UserID,
    val tokenHash: ByteArray,
    val expiresAt: Instant,
    val usedAt: Instant? = null,
) : AggregateRoot<PasswordResetID>() {

    fun isUsableAt(now: Instant) = usedAt == null && now.isBefore(expiresAt)

    fun use(now: Instant) = PasswordReset(id, userId, tokenHash, expiresAt, usedAt ?: now)

    companion object {
        private val TTL = Duration.ofMinutes(30)
        private const val TOKEN_BYTES = 32
        private val random = SecureRandom()
        private val encoder = Base64.getUrlEncoder().withoutPadding()

        fun issue(userId: UserID, now: Instant): Pair<PasswordReset, String> {
            val raw = encoder.encodeToString(ByteArray(TOKEN_BYTES).also(random::nextBytes))
            return PasswordReset(PasswordResetID.generate(), userId, hash(raw), now.plus(TTL)) to raw
        }

        fun hash(raw: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    }
}
