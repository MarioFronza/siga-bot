package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.application.UseCase

abstract class GetSyncStatusUseCase : UseCase<GetSyncStatusCommand, SyncStatusOutput?>()
