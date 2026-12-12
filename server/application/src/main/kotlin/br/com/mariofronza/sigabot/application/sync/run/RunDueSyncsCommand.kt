package br.com.mariofronza.sigabot.application.sync.run

import br.com.mariofronza.sigabot.domain.sync.SyncScope
import kotlinx.coroutines.CoroutineScope

data class RunDueSyncsCommand(val scope: SyncScope, val workers: CoroutineScope)
