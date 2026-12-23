package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepSuccess
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SigaCredentialInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.dashboard.DashboardExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.periods.PeriodsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.prelogin.CookieExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults.DashboardSemesterResultsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults.SemesterResultsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard.DashboardParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.periods.PeriodsParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.prelogin.CookieParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.semesterresults.SemesterResultsParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.semesterresults.SemesterResultsParser.SemesterResult
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

class SemesterResultsExtractionTest : FunSpec({

    val input = SemesterResultsExtractionInput(SigaCredentialInput("cpf", "password"), SyncScope.Period(AcademicPeriod(2026, 2)))

    test("gives every extraction its own SIGA session context") {
        val contexts = mutableListOf<ExtractorContext>()
        val cookieExtractor: CookieExtractor = mockk()
        coEvery { cookieExtractor.execute(any(), any()) } answers {
            contexts.add(secondArg())
            StepError("offline")
        }
        val extraction = SemesterResultsExtraction(
            cookieExtractor,
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )

        repeat(2) { runCatching { extraction.extract(input) } }

        contexts[0] shouldNotBeSameInstanceAs contexts[1]
    }

    test("reports SIGA as unavailable when a step does not succeed") {
        val cookieExtractor: CookieExtractor = mockk()
        coEvery { cookieExtractor.execute(any(), any()) } returns StepError("503")
        val extraction = SemesterResultsExtraction(
            cookieExtractor,
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )

        shouldThrow<SigaFailure.Unavailable> { extraction.extract(input) }
    }

    context("with SIGA answering the semester results") {
        val cookieExtractor: CookieExtractor = mockk()
        val dashboardExtractor: DashboardExtractor = mockk()
        val dashboardSemesterResultsExtractor: DashboardSemesterResultsExtractor = mockk()
        val periodsExtractor: PeriodsExtractor = mockk()
        val semesterResultsExtractor: SemesterResultsExtractor = mockk()
        val cookieParser: CookieParser = mockk(relaxed = true)
        val dashboardParser: DashboardParser = mockk(relaxed = true)
        val periodsParser: PeriodsParser = mockk()
        val semesterResultsParser: SemesterResultsParser = mockk()
        val partialGradesExtraction: PartialGradesExtraction = mockk()
        val extraction = SemesterResultsExtraction(
            cookieExtractor, dashboardExtractor, dashboardSemesterResultsExtractor, periodsExtractor, semesterResultsExtractor,
            cookieParser, dashboardParser, periodsParser, semesterResultsParser, partialGradesExtraction,
        )
        val grades = PartialGradesOutput(emptyList(), average = 7.0)

        beforeTest {
            coEvery { cookieExtractor.execute(any(), any()) } returns StepSuccess("cookie")
            coEvery { dashboardExtractor.execute(any(), any(), any()) } answers {
                secondArg<ExtractorContext>().headerSessionId = "JSESSIONID=mentor"
                StepSuccess("dashboard")
            }
            coEvery { dashboardSemesterResultsExtractor.execute(any(), any()) } returns StepSuccess("menu")
            coEvery { periodsExtractor.execute(any(), any()) } answers {
                secondArg<ExtractorContext>().headerSessionId = "JSESSIONID=legacy"
                StepSuccess("periods")
            }
            every { periodsParser.extractPeriods("periods") } returns mapOf("2026/2" to "215")
            coEvery { semesterResultsExtractor.execute(any(), any(), "215") } returns StepSuccess("results")
            every { semesterResultsParser.extractSemesterResults("results", "215") } returns SemesterResultsParser.SemesterResultsResponse(
                "2026/2", listOf(SemesterResult("Banco  de Dados", "ESO-1", null, 72, 0, null, "Cursando")), "ESO",
            )
        }

        test("attaches the partial grades of each subject by its name") {
            coEvery { partialGradesExtraction.extract(any(), any(), "dashboard", "JSESSIONID=mentor", listOf("2026/2")) } returns
                mapOf("2026/2" to mapOf("banco de dados" to grades))

            extraction.extract(input).semesterResultsPeriod.single().semesterResults.single().partialGrades shouldBe grades
        }

        test("keeps the semester results when SIGA fails to show the partial grades") {
            coEvery { partialGradesExtraction.extract(any(), any(), any(), any(), any()) } throws SigaFailure.LayoutChanged("no menu")

            extraction.extract(input).semesterResultsPeriod.single().semesterResults.single().partialGrades.shouldBeNull()
        }
    }
})
