package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Clock

class RequestSync(private val queue: SyncQueue, private val clock: Clock) {

    suspend operator fun invoke(studentId: UserID, scope: SyncScope) = queue.request(studentId, scope, clock.instant())
}
