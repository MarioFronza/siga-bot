package br.com.mariofronza.sigabot.application.user.delete

import br.com.mariofronza.sigabot.domain.user.UserID

data class DeleteUserCommand(val userId: UserID, val password: String)
