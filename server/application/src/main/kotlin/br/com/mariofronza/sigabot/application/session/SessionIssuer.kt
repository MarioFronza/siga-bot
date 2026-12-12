package br.com.mariofronza.sigabot.application.session

import br.com.mariofronza.sigabot.domain.session.AccessTokenGateway
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.User
import java.time.Clock
import java.time.Duration
import java.util.UUID

class SessionIssuer(
    private val sessions: SessionGateway,
    private val accessTokens: AccessTokenGateway,
    private val clock: Clock,
    private val refreshTtl: Duration = Duration.ofDays(30),
) {

    suspend fun issue(user: User, familyId: UUID? = null): Session {
        val (token, raw) = RefreshToken.issue(user.id, familyId, clock.instant(), refreshTtl)
        sessions.save(token)
        return Session(accessTokens.issue(user), raw, user.id)
    }
}
