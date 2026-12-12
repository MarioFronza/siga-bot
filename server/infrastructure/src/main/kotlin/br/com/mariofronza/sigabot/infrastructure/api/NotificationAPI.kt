package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.infrastructure.api.controllers.NotificationController
import br.com.mariofronza.sigabot.infrastructure.configuration.ACCESS
import io.ktor.server.auth.authenticate
import io.ktor.server.resources.get
import io.ktor.server.resources.post
import io.ktor.server.routing.Route

fun Route.notificationApi(controller: NotificationController) {
    authenticate(ACCESS) {
        get<Api.Me.Notifications> { request -> controller.list(call, request) }
        post<Api.Notifications> { controller.broadcast(call) }
        post<Api.Users.Notifications> { request -> controller.notify(call, request) }
    }
}
