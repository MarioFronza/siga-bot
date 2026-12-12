package br.com.mariofronza.sigabot.application.sync.request

import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.UserID

data class RequestSyncCommand(val studentId: UserID, val scope: SyncScope)
