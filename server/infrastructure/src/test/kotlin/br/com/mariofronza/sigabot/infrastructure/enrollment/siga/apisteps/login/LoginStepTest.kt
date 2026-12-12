package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.login

import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SigaCredentialInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

class LoginStepTest : FunSpec({

    val input = SemesterResultsExtractionInput(SigaCredentialInput("00000000000", "wrong"), SyncScope.Latest)
    lateinit var siga: SigaConnector

    fun answer(body: String, vararg cookies: String) {
        siga = SigaConnector(engine = MockEngine {
            respond(
                body,
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType to listOf("text/xml;charset=UTF-8"), HttpHeaders.SetCookie to cookies.toList()),
            )
        })
    }

    suspend fun login(): ExtractorContext {
        val context = ExtractorContext(url = "sigaSecurityG5/login.jsf")
        LoginStep().execute(siga, context, input)
        return context
    }

    test("reports a rejected credential when SIGA sends the login page back without a session") {
        answer(checkNotNull(javaClass.getResource("/siga/login-rejected.xml")).readText(), "JSESSIONID=abc; Path=/")

        shouldThrow<SigaFailure.CredentialRejected> { login() }
    }

    test("follows a login that opened a session") {
        answer(
            """<partial-response id="j_id1"><redirect url="https://siga.udesc.br/sigaSecurityG5/home.jsf"></redirect></partial-response>""",
            "JSESSIONID=abc", "etts=1", "mentor=2", "etp=3",
        )

        val context = login()

        context.url shouldBe "sigaSecurityG5/home.jsf"
        context.etts shouldBe "etts=1"
        context.etp shouldBe "etp=3"
    }
})
