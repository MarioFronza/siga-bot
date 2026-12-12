package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.domain.user.Role
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode

class OperationsAPITest : ApiSpec({

    test("rejects an unsupported api version") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.get("/api/v2/me") { bearer(user) }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
        }
    }

    test("answers 404 as a problem for an unknown route") {
        api {
            val response = client.get("/api/v1/nothing-here")

            response.status shouldBe HttpStatusCode.NotFound
            response.isProblem()
        }
    }

    test("reports liveness and readiness") {
        api(ready = true) {
            client.get("/health/live").status shouldBe HttpStatusCode.OK
            client.get("/health/ready").status shouldBe HttpStatusCode.OK
        }
        api(ready = false) {
            client.get("/health/ready").status shouldBe HttpStatusCode.ServiceUnavailable
        }
    }

    test("serves Prometheus metrics") {
        api {
            val response = client.get("/metrics")

            response.status shouldBe HttpStatusCode.OK
            response.bodyAsText() shouldStartWith "#"
        }
    }
})
