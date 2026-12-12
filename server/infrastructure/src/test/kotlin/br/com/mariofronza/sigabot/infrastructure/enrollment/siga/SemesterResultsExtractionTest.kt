package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SigaCredentialInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.prelogin.CookieExtractor
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.mockk.coEvery
import io.mockk.mockk

class SemesterResultsExtractionTest : FunSpec({

    test("gives every extraction its own SIGA session context") {
        val contexts = mutableListOf<ExtractorContext>()
        val cookieExtractor: CookieExtractor = mockk()
        coEvery { cookieExtractor.execute(any(), any()) } answers {
            contexts.add(secondArg())
            StepError("offline")
        }
        val extraction = SemesterResultsExtraction(
            cookieExtractor,
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        val input = SemesterResultsExtractionInput(SigaCredentialInput("cpf", "password"), SyncScope.Period(AcademicPeriod(2026, 2)))

        repeat(2) { runCatching { extraction.extract(input) } }

        contexts[0] shouldNotBeSameInstanceAs contexts[1]
    }

    test("reports SIGA as unavailable when a step does not succeed") {
        val cookieExtractor: CookieExtractor = mockk()
        coEvery { cookieExtractor.execute(any(), any()) } returns StepError("503")
        val extraction = SemesterResultsExtraction(
            cookieExtractor,
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        val input = SemesterResultsExtractionInput(SigaCredentialInput("cpf", "password"), SyncScope.Period(AcademicPeriod(2026, 2)))

        shouldThrow<SigaFailure.Unavailable> { extraction.extract(input) }
    }
})
