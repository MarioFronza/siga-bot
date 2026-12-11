package br.com.mariofronza.sigabot.application.user.retrieve.get

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID

data class UserOutput(val id: UserID, val email: Email, val fullName: String, val roles: Set<Role>) {

    companion object {
        fun from(user: User) = UserOutput(user.id, user.email, user.fullName, user.roles)
    }
}
