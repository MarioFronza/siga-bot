package br.com.mariofronza.sigabot.http

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.plugin
import io.ktor.server.routing.RoutingRoot
import io.ktor.server.routing.getAllRoutes
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class OpenApiTest : FunSpec({

    /** "/(authenticate access)/api/v1/me/[page?]/(method:GET)" becomes "GET /api/v1/me". */
    fun operationOf(route: String): String? {
        val segments = route.split("/").filter { it.isNotEmpty() }
        val last = segments.lastOrNull() ?: return null
        if (!last.startsWith("(method:")) return null
        val path = segments.filterNot { it.startsWith("(") || it.startsWith("[") }.joinToString("/", prefix = "/")
        return "${last.removeSurrounding("(method:", ")")} $path"
    }

    test("documents every API route and nothing else") {
        testApplication {
            var routes = emptyList<String>()
            application {
                api(ApiFixtures.dependencies())
                routes = plugin(RoutingRoot).getAllRoutes().mapNotNull { operationOf(it.toString()) }.filter { " /api/v1/" in it }
            }

            val response = client.get("/api/v1/openapi.json")

            response.status shouldBe HttpStatusCode.OK
            val paths = Json.parseToJsonElement(response.bodyAsText()).jsonObject.getValue("paths").jsonObject
            val documented = paths.flatMap { (path, operations) -> operations.jsonObject.keys.map { "${it.uppercase()} $path" } }
            documented shouldContainExactlyInAnyOrder routes
        }
    }
})
