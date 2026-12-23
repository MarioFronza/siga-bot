package br.com.mariofronza.sigabot.infrastructure.enrollment

import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.exceptions.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.exceptions.SigaUnavailable
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SemesterResultsExtraction
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.assertRaised
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.AssessmentRow
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultPeriod
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.succeeding
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import java.time.LocalDate

class SigaAcademicSystemGatewayTest : FunSpec({

    val extraction: SemesterResultsExtraction = mockk()
    val siga = SigaAcademicSystemGateway(extraction)
    val credentials = AcademicSystemGateway.Credentials("00000000000", "secret")
    val period = AcademicPeriod(2026, 1)

    fun sigaShows(periodText: String, grade: Double = 8.5) {
        coEvery { extraction.extract(any()) } returns SemesterResultsExtractionOutput(
            studentName = "Ana Souza",
            course = "Engenharia de Software",
            semesterResultsPeriod = listOf(
                SemesterResultPeriod(listOf(SemesterResultOutput("Banco de Dados", "ESO-1", grade, 72, 2, 95.0, "Aprovado")), periodText)
            ),
        )
    }

    test("translates the SIGA page into the domain") {
        sigaShows("2026/1")

        succeeding<AcademicSystemError, AcademicRecord> { siga.fetch(credentials, SyncScope.Period(period)) } shouldBe AcademicRecord(
            studentName = "Ana Souza",
            periods = listOf(period),
            results = listOf(
                AcademicRecord.Result(
                    SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", "Banco de Dados", 72),
                    SemesterOutcome(Grade(8.5), 2, Attendance(95.0), "Aprovado"),
                )
            ),
        )
    }

    test("translates the partial grades SIGA showed into the domain") {
        val partialGrades = PartialGradesOutput(listOf(AssessmentRow("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), 7.0, null)), 7.0)
        coEvery { extraction.extract(any()) } returns SemesterResultsExtractionOutput(
            studentName = "Ana Souza",
            course = "Engenharia de Software",
            semesterResultsPeriod = listOf(
                SemesterResultPeriod(listOf(SemesterResultOutput("Banco de Dados", "ESO-1", null, 72, 0, null, "Cursando", partialGrades)), "2026/1")
            ),
        )

        succeeding<AcademicSystemError, AcademicRecord> { siga.fetch(credentials, SyncScope.Latest) }.results.single().partialGrades shouldBe
            PartialGrades(listOf(Assessment("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), Grade(7.0), null)), Grade(7.0))
    }

    test("reports a layout change when SIGA shows something the domain rejects") {
        sigaShows("Extensão")

        assertRaised<AcademicSystemError> { siga.fetch(credentials, SyncScope.Period(period)) }.shouldBeInstanceOf<SigaLayoutChanged>()
    }

    test("reports SIGA as unavailable when the connection fails") {
        coEvery { extraction.extract(any()) } throws IOException("connection reset")

        assertRaised<AcademicSystemError> { siga.fetch(credentials, SyncScope.Everything) }.shouldBeInstanceOf<SigaUnavailable>()
    }

    test("reports a credential SIGA rejected during the login") {
        coEvery { extraction.extract(any()) } throws SigaFailure.CredentialRejected()

        assertRaised<AcademicSystemError> { siga.fetch(credentials, SyncScope.Everything) } shouldBe SigaCredentialRejected
    }
})
