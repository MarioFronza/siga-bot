package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.SyncRequest
import br.com.mariofronza.sigabot.api.SyncScope as SyncScopeRequest
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncCommand
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusCommand
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusUseCase
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.infrastructure.configuration.user
import br.com.mariofronza.sigabot.infrastructure.sync.presenters.toApi
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond

class SyncController(
    private val requestSync: RequestSyncUseCase,
    private val getSyncStatus: GetSyncStatusUseCase,
) {

    suspend fun status(call: ApplicationCall) {
        val student = call.user(Role.STUDENT)
        val status = getSyncStatus.execute(GetSyncStatusCommand(student.id))
            ?: throw ProblemException(HttpStatusCode.NotFound, "No sync is scheduled for this student")
        call.respond(status.toApi())
    }

    suspend fun request(call: ApplicationCall) {
        val student = call.user(Role.STUDENT)
        requestSync.execute(RequestSyncCommand(student.id, scopeOf(call.receive<SyncRequest>())))
        call.response.header(HttpHeaders.Location, "/api/v1/me/sync")
        call.respond(HttpStatusCode.Accepted)
    }

    private fun scopeOf(request: SyncRequest): SyncScope {
        if (request.scope == SyncScopeRequest.FULL) return SyncScope.Everything
        val year = request.year
        val term = request.term
        if (year == null || term == null) throw badRequest("year and term are required to sync one term")
        return SyncScope.Period(AcademicPeriod(year, term))
    }
}
