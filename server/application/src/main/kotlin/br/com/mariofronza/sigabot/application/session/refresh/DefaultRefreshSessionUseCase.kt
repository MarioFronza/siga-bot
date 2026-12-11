package br.com.mariofronza.sigabot.application.session.refresh

import arrow.core.raise.either
import br.com.mariofronza.sigabot.application.session.Session
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class DefaultRefreshSessionUseCase(
    private val sessions: SessionGateway,
    private val users: UserGateway,
    private val issuer: SessionIssuer,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : RefreshSessionUseCase() {

    override suspend fun execute(input: RefreshSessionCommand) = either {
        val now = clock.instant()
        val outcome = transaction.inTransaction {
            val token = sessions.findByHash(RefreshToken.hash(input.refreshToken)) ?: return@inTransaction Refused("unknown token")
            if (token.isRevoked) {
                sessions.revokeFamily(token.familyId, now)
                return@inTransaction Refused("token reused, its session was revoked")
            }
            if (!token.isUsableAt(now)) return@inTransaction Refused("token expired")
            val user = users.findById(token.userId)?.takeIf { it.isActive } ?: return@inTransaction Refused("user is gone")
            sessions.save(token.revoke(now))
            Rotated(issuer.issue(user, token.familyId))
        }
        when (outcome) {
            is Rotated -> RefreshSessionOutput.from(outcome.session)
            is Refused -> raise(InvalidRefreshToken(outcome.reason))
        }
    }

    private sealed interface Outcome
    private data class Rotated(val session: Session) : Outcome
    private data class Refused(val reason: String) : Outcome
}
