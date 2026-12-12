package br.com.mariofronza.sigabot.infrastructure.user.presenters

import br.com.mariofronza.sigabot.api.Role as RoleResponse
import br.com.mariofronza.sigabot.api.User as UserResponse
import br.com.mariofronza.sigabot.application.user.create.CreateUserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.list.UserListOutput
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserID

fun CreateUserOutput.toApi() = userResponse(id, email, fullName, roles)

fun UserOutput.toApi() = userResponse(id, email, fullName, roles)

fun UserListOutput.toApi() = userResponse(id, email, fullName, roles)

private fun userResponse(id: UserID, email: Email, fullName: String, roles: Set<Role>) =
    UserResponse(id.toString(), email.value, fullName, roles.map { RoleResponse.valueOf(it.name) }.toSet())
