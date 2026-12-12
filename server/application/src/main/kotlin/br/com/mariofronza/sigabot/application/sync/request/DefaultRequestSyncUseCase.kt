package br.com.mariofronza.sigabot.application.sync.request

import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import java.time.Clock

class DefaultRequestSyncUseCase(private val syncJobs: SyncJobGateway, private val clock: Clock) : RequestSyncUseCase() {

    override suspend fun execute(input: RequestSyncCommand) = syncJobs.request(input.studentId, input.scope, clock.instant())
}
