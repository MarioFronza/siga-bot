package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.NewPasswordRequest
import br.com.mariofronza.sigabot.api.PasswordResetRequest
import br.com.mariofronza.sigabot.application.passwordreset.request.RequestPasswordResetCommand
import br.com.mariofronza.sigabot.application.passwordreset.request.RequestPasswordResetUseCase
import br.com.mariofronza.sigabot.application.passwordreset.reset.ResetPasswordCommand
import br.com.mariofronza.sigabot.application.passwordreset.reset.ResetPasswordUseCase
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond

class PasswordResetController(
    private val requestPasswordReset: RequestPasswordResetUseCase,
    private val resetPassword: ResetPasswordUseCase,
) {

    suspend fun request(call: ApplicationCall) {
        val (email) = call.receive<PasswordResetRequest>()
        requestPasswordReset.execute(RequestPasswordResetCommand(email))
        call.respond(HttpStatusCode.Accepted)
    }

    suspend fun reset(call: ApplicationCall, token: String) {
        val (password) = call.receive<NewPasswordRequest>()
        call.answering {
            resetPassword.execute(ResetPasswordCommand(token, password)).bind()
            call.respond(HttpStatusCode.NoContent)
        }
    }
}
