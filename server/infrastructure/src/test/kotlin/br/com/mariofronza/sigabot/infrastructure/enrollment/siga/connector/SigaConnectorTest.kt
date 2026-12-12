package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SigaConnectorTest : FunSpec({

    fun recording(requests: MutableList<HttpRequestData>) = MockEngine { request ->
        requests.add(request)
        respondOk("<html></html>")
    }

    test("gives up on a SIGA that does not answer in time") {
        val engine = MockEngine {
            delay(2.seconds)
            respondOk()
        }
        val siga = SigaConnector(requestTimeout = 300.milliseconds, engine = engine)

        shouldThrow<IOException> { siga.get("sigaSecurityG5") }
    }

    test("resolves the paths SIGA hands out the way a browser does") {
        val requests = mutableListOf<HttpRequestData>()
        val siga = SigaConnector(baseUrl = "https://siga.udesc.br/", engine = recording(requests))

        siga.get("sigaSecurityG5/login.jsf?x=1")
        siga.get("/siga/com/consulta.do")
        siga.get("https://siga.udesc.br/sigaSecurityG5/home.jsf")

        requests.map { it.url.toString() } shouldBe listOf(
            "https://siga.udesc.br/sigaSecurityG5/login.jsf?x=1",
            "https://siga.udesc.br/siga/com/consulta.do",
            "https://siga.udesc.br/sigaSecurityG5/home.jsf",
        )
    }

    test("posts the form url-encoded with the given cookie") {
        val requests = mutableListOf<HttpRequestData>()
        val siga = SigaConnector(engine = recording(requests))

        siga.post("sigaSecurityG5/login.jsf", "JSESSIONID=abc", mapOf("login" to "000", "senha" to "a b&c"))

        val request = requests.single()
        request.headers[HttpHeaders.Cookie] shouldBe "JSESSIONID=abc"
        String((request.body as OutgoingContent.ByteArrayContent).bytes()) shouldBe "login=000&senha=a+b%26c"
    }

    test("keeps every Set-Cookie header in the order SIGA sent them") {
        val engine = MockEngine {
            respond("ok", HttpStatusCode.OK, headersOf(HttpHeaders.SetCookie, listOf("JSESSIONID=abc; Path=/", "etts=1")))
        }

        val response = SigaConnector(engine = engine).get("sigaSecurityG5")

        response.setCookies shouldBe listOf("JSESSIONID=abc; Path=/", "etts=1")
        response.body shouldBe "ok"
    }
})
