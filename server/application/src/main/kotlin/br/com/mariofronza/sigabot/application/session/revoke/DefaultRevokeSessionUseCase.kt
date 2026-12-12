package br.com.mariofronza.sigabot.application.session.revoke

import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import java.time.Clock

class DefaultRevokeSessionUseCase(
    private val sessions: SessionGateway,
    private val clock: Clock,
) : RevokeSessionUseCase() {

    override suspend fun execute(input: RevokeSessionCommand) {
        sessions.findByHash(RefreshToken.hash(input.refreshToken))?.let { sessions.revokeFamily(it.familyId, clock.instant()) }
    }
}
