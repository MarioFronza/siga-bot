package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsUseCase
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsUseCase
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.infrastructure.configuration.user
import br.com.mariofronza.sigabot.infrastructure.enrollment.presenters.toApi
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond

class EnrollmentController(
    private val listEnrolledPeriods: ListEnrolledPeriodsUseCase,
    private val listEnrollments: ListEnrollmentsUseCase,
) {

    suspend fun periods(call: ApplicationCall) {
        val student = call.user(Role.STUDENT)
        call.respond(listEnrolledPeriods.execute(ListEnrolledPeriodsCommand(student.id)).map { it.toApi() })
    }

    suspend fun list(call: ApplicationCall, request: Api.Me.Terms.Enrollments) {
        val student = call.user(Role.STUDENT)
        call.respond(listEnrollments.execute(ListEnrollmentsCommand(student.id, request.year, request.term)).map { it.toApi() })
    }
}
