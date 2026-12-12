package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.infrastructure.api.controllers.ProblemJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication

class WebAppTest : FunSpec({

    fun webApp(block: suspend io.ktor.server.testing.ApplicationTestBuilder.() -> Unit) = testApplication {
        application { api(ApiFixtures.dependencies()) }
        block()
    }

    test("serves the web app at the root") {
        webApp {
            val response = client.get("/")

            response.status shouldBe HttpStatusCode.OK
            response.contentType()?.withoutParameters() shouldBe ContentType.Text.Html
            response.bodyAsText() shouldContain "app.js"
        }
    }

    test("answers a deep link with the web app, so it can route on its own") {
        webApp {
            val response = client.get("/terms/2026/1")

            response.status shouldBe HttpStatusCode.OK
            response.bodyAsText() shouldContain "app.js"
        }
    }

    test("serves the wasm module as application/wasm") {
        webApp {
            val response = client.get("/app.wasm")

            response.status shouldBe HttpStatusCode.OK
            response.contentType()?.withoutParameters() shouldBe ContentType("application", "wasm")
        }
    }

    test("keeps answering an unknown API route with a problem") {
        webApp {
            val response = client.get("/api/v1/unknown")

            response.status shouldBe HttpStatusCode.NotFound
            response.contentType()?.withoutParameters() shouldBe ProblemJson
        }
    }

    test("keeps the operational routes ahead of the web app") {
        webApp {
            client.get("/health/live").bodyAsText() shouldBe """{"status":"UP"}"""
        }
    }
})
