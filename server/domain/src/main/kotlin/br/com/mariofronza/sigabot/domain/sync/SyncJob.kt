package br.com.mariofronza.sigabot.domain.sync

import br.com.mariofronza.sigabot.domain.user.UserID

data class SyncJob(val userId: UserID, val attempts: Int, val requested: SyncScope? = null)
