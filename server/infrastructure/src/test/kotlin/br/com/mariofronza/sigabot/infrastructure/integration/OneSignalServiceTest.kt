package br.com.mariofronza.sigabot.infrastructure.integration

import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalRejectedException
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class OneSignalServiceTest : FunSpec({

    val baseUrl = "https://onesignal.test/api/v1/notifications/"

    fun HttpRequestData.text() = String((body as OutgoingContent.ByteArrayContent).bytes())

    test("sends a push to one user with the API key") {
        val requests = mutableListOf<HttpRequestData>()
        val oneSignal = OneSignalService("key", baseUrl, engine = MockEngine { request ->
            requests.add(request)
            respondOk("""{"id":"n1"}""")
        })

        oneSignal.sendMessageToUser("user-1", "oi")

        val request = requests.single()
        request.url.toString() shouldBe baseUrl
        request.headers[HttpHeaders.Authorization] shouldBe "Basic key"
        request.text() shouldBe """{"app_id":"${OneSignalService.APP_ID}","included_segments":[],"include_external_user_ids":["user-1"],"data":{"foo":"bar"},"contents":{"en":"oi"}}"""
    }

    test("broadcasts to every subscribed user") {
        val requests = mutableListOf<HttpRequestData>()
        val oneSignal = OneSignalService("key", baseUrl, engine = MockEngine { request ->
            requests.add(request)
            respondOk("{}")
        })

        oneSignal.sendMessageToAllUsers("oi")

        requests.single().text() shouldContain """"included_segments":["Subscribed Users"]"""
    }

    test("fails when OneSignal rejects the push, so the outbox retries it") {
        val oneSignal = OneSignalService("key", baseUrl, engine = MockEngine {
            respond("""{"errors":["rate limited"]}""", HttpStatusCode.TooManyRequests)
        })

        val error = shouldThrow<OneSignalRejectedException> { oneSignal.sendMessageToUser("user-1", "oi") }

        error.message shouldContain "429"
        error.message shouldContain "rate limited"
    }

    test("fails when a broadcast is rejected") {
        val oneSignal = OneSignalService("key", baseUrl, engine = MockEngine { respond("", HttpStatusCode.InternalServerError) })

        shouldThrow<OneSignalRejectedException> { oneSignal.sendMessageToAllUsers("oi") }
    }

    test("gives up on a OneSignal that does not answer in time, so the outbox retries") {
        val oneSignal = OneSignalService("key", baseUrl, callTimeout = 300.milliseconds, engine = MockEngine {
            delay(2.seconds)
            respondOk("{}")
        })

        shouldThrow<IOException> { oneSignal.sendMessageToUser("user-1", "oi") }
    }
})
