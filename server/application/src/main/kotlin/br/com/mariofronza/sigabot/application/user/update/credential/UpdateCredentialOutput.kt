package br.com.mariofronza.sigabot.application.user.update.credential

import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID

data class UpdateCredentialOutput(val id: UserID) {

    companion object {
        fun from(user: User) = UpdateCredentialOutput(user.id)
    }
}
