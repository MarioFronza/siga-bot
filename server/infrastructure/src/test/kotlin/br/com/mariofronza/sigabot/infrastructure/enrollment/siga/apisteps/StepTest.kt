package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StepTest : FunSpec({

    val step = object : Step() {}

    test("reports a layout change when a successful response has no body") {
        shouldThrow<SigaFailure.LayoutChanged> { with(step) { SigaResponse(204, emptyList(), "").getBody() } }
    }

    test("reports a failed step when SIGA answers with an error status") {
        with(step) { SigaResponse(503, emptyList(), "down").getBody() } shouldBe StepResponse.StepError("SIGA answered 503")
    }

    test("keeps the session when SIGA sets no new one") {
        val context = ExtractorContext(headerSessionId = "JSESSIONID=legacy")

        with(step) { SigaResponse(200, emptyList(), "<html></html>").updateSessionId(context, position = 0) }

        context.headerSessionId shouldBe "JSESSIONID=legacy"
    }

    test("keeps the session when SIGA sets only other cookies") {
        val context = ExtractorContext(headerSessionId = "JSESSIONID=legacy")

        with(step) { SigaResponse(200, listOf("ETL=PADRAO; Path=/; Secure"), "<html></html>").updateSessionId(context, position = 0) }

        context.headerSessionId shouldBe "JSESSIONID=legacy"
    }
})
