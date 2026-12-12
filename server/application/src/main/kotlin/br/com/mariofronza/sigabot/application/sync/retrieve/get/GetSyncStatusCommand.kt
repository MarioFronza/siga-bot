package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.domain.user.UserID

data class GetSyncStatusCommand(val studentId: UserID)
