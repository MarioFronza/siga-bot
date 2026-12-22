package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.PasswordResetController
import br.com.mariofronza.sigabot.infrastructure.configuration.SigaLogin
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.resources.post
import io.ktor.server.resources.put
import io.ktor.server.routing.Route

fun Route.passwordResetApi(controller: PasswordResetController) {
    rateLimit(SigaLogin) {
        post<Api.PasswordResets> { controller.request(call) }
        put<Api.PasswordResets.Token> { controller.reset(call, it.token) }
    }
}
