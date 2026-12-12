package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.domain.sync.SyncStatus
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Clock

class ShowSyncStatus(private val queue: SyncQueue, private val clock: Clock) {

    suspend operator fun invoke(studentId: UserID): SyncStatus? = queue.statusOf(studentId, clock.instant())
}
