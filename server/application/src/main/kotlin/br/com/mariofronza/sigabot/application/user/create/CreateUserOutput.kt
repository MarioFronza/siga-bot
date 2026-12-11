package br.com.mariofronza.sigabot.application.user.create

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID

data class CreateUserOutput(val id: UserID, val email: Email, val fullName: String, val roles: Set<Role>) {

    companion object {
        fun from(user: User) = CreateUserOutput(user.id, user.email, user.fullName, user.roles)
    }
}
