package br.com.mariofronza.sigabot.infrastructure.api.controllers

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respondText
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OperationsController(
    private val registry: PrometheusMeterRegistry,
    private val isReady: () -> Boolean,
) {

    suspend fun live(call: ApplicationCall) = call.respondText("""{"status":"UP"}""", ContentType.Application.Json)

    suspend fun ready(call: ApplicationCall) {
        val ready = withContext(Dispatchers.IO) { runCatching(isReady).getOrDefault(false) }
        val status = if (ready) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable
        call.respondText("""{"status":"${if (ready) "UP" else "DOWN"}"}""", ContentType.Application.Json, status)
    }

    suspend fun metrics(call: ApplicationCall) =
        call.respondText(registry.scrape(), ContentType.parse("text/plain; version=0.0.4; charset=utf-8"))

    suspend fun openApi(call: ApplicationCall) {
        val document = checkNotNull(OperationsController::class.java.getResource("/openapi.json")) { "openapi.json is missing" }.readText()
        call.respondText(document, ContentType.Application.Json)
    }
}
