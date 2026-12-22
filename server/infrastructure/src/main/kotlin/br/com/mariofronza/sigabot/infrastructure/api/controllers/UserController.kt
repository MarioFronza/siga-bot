package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.api.DeleteAccountRequest
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import br.com.mariofronza.sigabot.application.user.create.CreateUserCommand
import br.com.mariofronza.sigabot.application.user.create.CreateUserUseCase
import br.com.mariofronza.sigabot.application.user.delete.DeleteUserCommand
import br.com.mariofronza.sigabot.application.user.delete.DeleteUserUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.list.ListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialCommand
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import br.com.mariofronza.sigabot.infrastructure.api.searchOf
import br.com.mariofronza.sigabot.infrastructure.api.toApi
import br.com.mariofronza.sigabot.infrastructure.configuration.user
import br.com.mariofronza.sigabot.infrastructure.user.presenters.toApi
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond

class UserController(
    private val createUser: CreateUserUseCase,
    private val listUsers: ListUsersUseCase,
    private val updateCredential: UpdateCredentialUseCase,
    private val deleteUser: DeleteUserUseCase,
) {

    suspend fun create(call: ApplicationCall) {
        val (email, password, credential) = call.receive<SignUpRequest>()
        call.answering {
            val user = createUser.execute(CreateUserCommand(email, password, credential.cpf, credential.password))
                .mapLeft(::signUpFields)
                .bind()
            call.response.header(HttpHeaders.Location, "/api/v1/me")
            call.respond(HttpStatusCode.Created, user.toApi())
        }
    }

    suspend fun me(call: ApplicationCall) = call.respond(call.user().toApi())

    suspend fun list(call: ApplicationCall, request: Api.Users) {
        call.user(Role.ADMIN)
        val query = request.query ?: throw badRequest("Required parameter 'query' is not present.")
        call.respond(listUsers.execute(searchOf(request.page, request.size, query)).toApi { it.toApi() })
    }

    suspend fun updateCredential(call: ApplicationCall) {
        val student = call.user(Role.STUDENT)
        val (cpf, password) = call.receive<SigaCredential>()
        call.answering {
            updateCredential.execute(UpdateCredentialCommand(student.id, cpf, password)).bind()
            call.respond(HttpStatusCode.NoContent)
        }
    }

    suspend fun delete(call: ApplicationCall) {
        val user = call.user()
        val (password) = call.receive<DeleteAccountRequest>()
        call.answering {
            deleteUser.execute(DeleteUserCommand(user.id, password)).bind()
            call.respond(HttpStatusCode.NoContent)
        }
    }

    private fun signUpFields(error: DomainError): DomainError =
        if (error is InvalidInput) {
            InvalidInput(Notification(error.notification.errors.map { it.copy(field = SIGN_UP_FIELDS[it.field] ?: it.field) }))
        } else {
            error
        }

    companion object {
        private val SIGN_UP_FIELDS = mapOf("cpf" to "sigaCredential.cpf", "sigaPassword" to "sigaCredential.password")
    }
}
