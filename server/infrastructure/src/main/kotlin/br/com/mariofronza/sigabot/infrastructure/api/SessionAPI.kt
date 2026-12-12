package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.SessionController
import br.com.mariofronza.sigabot.infrastructure.configuration.SigaLogin
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.resources.post
import io.ktor.server.routing.Route

fun Route.sessionApi(controller: SessionController) {
    rateLimit(SigaLogin) {
        post<Api.Sessions> { controller.create(call) }
        post<Api.Sessions.Refresh> { controller.refresh(call) }
    }
    post<Api.Sessions.Revoke> { controller.revoke(call) }
}
