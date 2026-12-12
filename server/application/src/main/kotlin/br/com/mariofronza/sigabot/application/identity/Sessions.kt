package br.com.mariofronza.sigabot.application.identity

import arrow.core.raise.Raise
import arrow.core.raise.context.raise
import br.com.mariofronza.sigabot.application.identity.port.AccessTokenIssuer
import br.com.mariofronza.sigabot.application.identity.port.RefreshTokenRepository
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.exceptions.SessionError
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Clock
import java.time.Duration
import java.util.UUID

data class Session(val accessToken: String, val refreshToken: String, val userId: UserID)

class OpenSession(
    private val tokens: RefreshTokenRepository,
    private val accessTokens: AccessTokenIssuer,
    private val clock: Clock,
    private val refreshTtl: Duration = Duration.ofDays(30),
) {

    suspend operator fun invoke(user: User): Session = open(user, familyId = null)

    internal suspend fun open(user: User, familyId: UUID?): Session {
        val (token, raw) = RefreshToken.issue(user.id, familyId, clock.instant(), refreshTtl)
        tokens.save(token)
        return Session(accessTokens.issue(user), raw, user.id)
    }
}

class RefreshSession(
    private val tokens: RefreshTokenRepository,
    private val users: UserRepository,
    private val openSession: OpenSession,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) {

    context(_: Raise<SessionError>)
    suspend operator fun invoke(rawRefreshToken: String): Session {
        val now = clock.instant()
        val outcome = transaction.inTransaction {
            val token = tokens.findByHash(RefreshToken.hash(rawRefreshToken)) ?: return@inTransaction Refused("unknown token")
            if (token.isRevoked) {
                tokens.revokeFamily(token.familyId, now)
                return@inTransaction Refused("token reused, its session was revoked")
            }
            if (!token.isUsableAt(now)) return@inTransaction Refused("token expired")
            val user = users.findById(token.userId)?.takeIf { it.isActive } ?: return@inTransaction Refused("user is gone")
            tokens.save(token.revoke(now))
            Rotated(openSession.open(user, token.familyId))
        }
        return when (outcome) {
            is Rotated -> outcome.session
            is Refused -> raise(InvalidRefreshToken(outcome.reason))
        }
    }

    private sealed interface Outcome
    private data class Rotated(val session: Session) : Outcome
    private data class Refused(val reason: String) : Outcome
}

class RevokeSession(
    private val tokens: RefreshTokenRepository,
    private val clock: Clock,
) {

    suspend operator fun invoke(rawRefreshToken: String) {
        tokens.findByHash(RefreshToken.hash(rawRefreshToken))?.let { tokens.revokeFamily(it.familyId, clock.instant()) }
    }
}
