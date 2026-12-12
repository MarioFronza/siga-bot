package br.com.mariofronza.sigabot.application.sync.student

import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.User

data class SyncStudentCommand(val student: User, val scope: SyncScope)
