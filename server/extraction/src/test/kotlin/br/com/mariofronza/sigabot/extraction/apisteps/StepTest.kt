package br.com.mariofronza.sigabot.extraction.apisteps

import br.com.mariofronza.sigabot.extraction.connector.SigaResponse
import br.com.mariofronza.sigabot.usecases.academic.port.SigaLayoutChangedException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StepTest : FunSpec({

    val step = object : Step() {}

    test("reports a layout change when a successful response has no body") {
        shouldThrow<SigaLayoutChangedException> { with(step) { SigaResponse(204, emptyList(), "").getBody() } }
    }

    test("reports a failed step when SIGA answers with an error status") {
        with(step) { SigaResponse(503, emptyList(), "down").getBody() } shouldBe StepResponse.StepError("SIGA answered 503")
    }
})
