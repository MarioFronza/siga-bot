package br.com.mariofronza.sigabot.application.user.update.credential

import br.com.mariofronza.sigabot.domain.user.UserID

data class UpdateCredentialCommand(val userId: UserID, val cpf: String, val password: String)
