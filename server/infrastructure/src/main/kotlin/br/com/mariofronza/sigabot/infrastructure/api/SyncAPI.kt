package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.SyncController
import br.com.mariofronza.sigabot.infrastructure.configuration.ACCESS
import br.com.mariofronza.sigabot.infrastructure.configuration.SigaLogin
import io.ktor.server.auth.authenticate
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.resources.get
import io.ktor.server.resources.post
import io.ktor.server.routing.Route

fun Route.syncApi(controller: SyncController) {
    authenticate(ACCESS) {
        get<Api.Me.Sync> { controller.status(call) }
    }
    rateLimit(SigaLogin) {
        authenticate(ACCESS) {
            post<Api.Me.Syncs> { controller.request(call) }
        }
    }
}
