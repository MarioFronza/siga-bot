package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.academic.port.SyncScope
import java.time.Clock

class RequestSync(private val queue: SyncQueue, private val clock: Clock) {

    suspend operator fun invoke(studentId: UserId, scope: SyncScope) = queue.request(studentId, scope, clock.instant())
}
