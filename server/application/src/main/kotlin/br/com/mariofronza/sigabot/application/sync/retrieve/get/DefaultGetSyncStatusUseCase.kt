package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import java.time.Clock

class DefaultGetSyncStatusUseCase(private val syncJobs: SyncJobGateway, private val clock: Clock) : GetSyncStatusUseCase() {

    override suspend fun execute(input: GetSyncStatusCommand) =
        syncJobs.statusOf(input.studentId, clock.instant())?.let(SyncStatusOutput::from)
}
