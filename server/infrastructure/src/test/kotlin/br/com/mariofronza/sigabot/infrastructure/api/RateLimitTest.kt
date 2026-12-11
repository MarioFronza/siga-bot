package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.infrastructure.api.security.clientAddress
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

    test("ignores X-Forwarded-For from a public peer, so a spoofed header cannot dodge the limit") {
        clientAddress(peer = "203.0.113.7", forwardedFor = "1.1.1.1") shouldBe "203.0.113.7"
        clientAddress(peer = "203.0.113.7", forwardedFor = "2.2.2.2") shouldBe "203.0.113.7"
        clientAddress(peer = "2001:db8::1", forwardedFor = "1.1.1.1") shouldBe "2001:db8::1"
    }

    test("honours the first X-Forwarded-For hop from a loopback, private or link-local peer") {
        listOf("127.0.0.1", "::1", "10.0.0.5", "172.16.3.4", "172.31.255.1", "192.168.1.10", "fd12::1", "fe80::1", "169.254.1.1", "localhost")
            .forEach { peer -> clientAddress(peer, forwardedFor = "1.1.1.1, 10.0.0.2") shouldBe "1.1.1.1" }
    }

    test("keys on the peer when a private peer sends no X-Forwarded-For") {
        clientAddress(peer = "10.0.0.5", forwardedFor = null) shouldBe "10.0.0.5"
        clientAddress(peer = "172.32.0.1", forwardedFor = "1.1.1.1") shouldBe "172.32.0.1"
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
