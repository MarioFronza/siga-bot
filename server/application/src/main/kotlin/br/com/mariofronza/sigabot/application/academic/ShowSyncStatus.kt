package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.academic.port.SyncStatus
import java.time.Clock

class ShowSyncStatus(private val queue: SyncQueue, private val clock: Clock) {

    suspend operator fun invoke(studentId: UserId): SyncStatus? = queue.statusOf(studentId, clock.instant())
}
