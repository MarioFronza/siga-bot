package br.com.mariofronza.sigabot.application.notification.create.direct

import br.com.mariofronza.sigabot.domain.user.UserID

data class NotifyStudentCommand(val recipientId: UserID, val message: String)
