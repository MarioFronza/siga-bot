package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.UserController
import br.com.mariofronza.sigabot.infrastructure.configuration.ACCESS
import br.com.mariofronza.sigabot.infrastructure.configuration.SigaLogin
import io.ktor.server.auth.authenticate
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.resources.delete
import io.ktor.server.resources.get
import io.ktor.server.resources.post
import io.ktor.server.resources.put
import io.ktor.server.routing.Route

fun Route.userApi(controller: UserController) {
    rateLimit(SigaLogin) {
        post<Api.Users> { controller.create(call) }
        authenticate(ACCESS) {
            put<Api.Me.SigaCredential> { controller.updateCredential(call) }
            delete<Api.Me> { controller.delete(call) }
        }
    }
    authenticate(ACCESS) {
        get<Api.Me> { controller.me(call) }
        get<Api.Users> { request -> controller.list(call, request) }
    }
}
