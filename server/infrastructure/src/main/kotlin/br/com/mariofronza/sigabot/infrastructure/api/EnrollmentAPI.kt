package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.EnrollmentController
import br.com.mariofronza.sigabot.infrastructure.configuration.ACCESS
import io.ktor.server.auth.authenticate
import io.ktor.server.resources.get
import io.ktor.server.routing.Route

fun Route.enrollmentApi(controller: EnrollmentController) {
    authenticate(ACCESS) {
        get<Api.Me.Terms> { controller.periods(call) }
        get<Api.Me.Terms.Enrollments> { request -> controller.list(call, request) }
    }
}
