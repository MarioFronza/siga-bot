package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.RefreshRequest
import br.com.mariofronza.sigabot.application.session.create.CreateSessionCommand
import br.com.mariofronza.sigabot.application.session.create.CreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionCommand
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionCommand
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionUseCase
import br.com.mariofronza.sigabot.infrastructure.session.presenters.toApi
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond

class SessionController(
    private val createSession: CreateSessionUseCase,
    private val refreshSession: RefreshSessionUseCase,
    private val revokeSession: RevokeSessionUseCase,
) {

    suspend fun create(call: ApplicationCall) {
        val (email, password) = call.receive<Credentials>()
        call.answering {
            val session = createSession.execute(CreateSessionCommand(email, password)).bind()
            call.response.header(HttpHeaders.Authorization, "Bearer ${session.accessToken}")
            call.respond(session.toApi())
        }
    }

    suspend fun refresh(call: ApplicationCall) {
        val (refreshToken) = call.receive<RefreshRequest>()
        call.answering { call.respond(refreshSession.execute(RefreshSessionCommand(refreshToken)).bind().toApi()) }
    }

    suspend fun revoke(call: ApplicationCall) {
        val (refreshToken) = call.receive<RefreshRequest>()
        revokeSession.execute(RevokeSessionCommand(refreshToken))
        call.respond(HttpStatusCode.NoContent)
    }
}
