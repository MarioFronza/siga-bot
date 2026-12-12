package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.infrastructure.api.controllers.OperationsController
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.operationsApi(controller: OperationsController) {
    get("/health/live") { controller.live(call) }
    get("/health/ready") { controller.ready(call) }
    get("/metrics") { controller.metrics(call) }
    get("/api/v1/openapi.json") { controller.openApi(call) }
}
