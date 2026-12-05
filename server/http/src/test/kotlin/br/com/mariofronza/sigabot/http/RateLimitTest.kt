package br.com.mariofronza.sigabot.http

import br.com.mariofronza.sigabot.http.security.JWTUtil
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.mockk.mockk

class RateLimitTest : FunSpec({

    fun limited(perMinute: Int, block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            api(ApiFixtures.dependencies(perMinute))
        }
        block()
    }

    fun HttpRequestBuilder.from(address: String) = header(HttpHeaders.XForwardedFor, address)

    suspend fun ApplicationTestBuilder.login(address: String = "1.1.1.1"): HttpResponse = client.post("/api/v1/sessions") {
        from(address)
        contentType(ContentType.Application.Json)
        setBody("""{"email":"ana@test.com","password":"app-password"}""")
    }

    test("answers 429 with Retry-After once an address goes over the limit on login") {
        limited(perMinute = 1) {
            login().status shouldNotBe HttpStatusCode.TooManyRequests

            val refused = login()

            refused.status shouldBe HttpStatusCode.TooManyRequests
            refused.headers[HttpHeaders.RetryAfter] shouldBe "60"
            refused.contentType()?.withoutParameters() shouldBe ContentType("application", "problem+json")
        }
    }

    test("counts each client address apart") {
        limited(perMinute = 1) {
            login("1.1.1.1")
            login("2.2.2.2").status shouldNotBe HttpStatusCode.TooManyRequests
        }
    }

    test("limits the routes that lead to a SIGA login") {
        limited(perMinute = 0) {
            client.post("/api/v1/users") { from("1.1.1.1") }.status shouldBe HttpStatusCode.TooManyRequests
            client.post("/api/v1/sessions/refresh") { from("1.1.1.1") }.status shouldBe HttpStatusCode.TooManyRequests
            client.post("/api/v1/me/syncs") { from("1.1.1.1") }.status shouldBe HttpStatusCode.TooManyRequests
            client.put("/api/v1/me/siga-credential") { from("1.1.1.1") }.status shouldBe HttpStatusCode.TooManyRequests
        }
    }

    test("leaves other routes alone") {
        limited(perMinute = 0) {
            client.get("/api/v1/me/sync") { from("1.1.1.1") }.status shouldNotBe HttpStatusCode.TooManyRequests
            client.get("/api/v1/me") { from("1.1.1.1") }.status shouldNotBe HttpStatusCode.TooManyRequests
        }
    }
})
