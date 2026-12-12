package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Clock

class RequestSync(private val queue: SyncJobGateway, private val clock: Clock) {

    suspend operator fun invoke(studentId: UserID, scope: SyncScope) = queue.request(studentId, scope, clock.instant())
}
