package br.com.mariofronza.sigabot.infrastructure.enrollment

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.exceptions.SigaUnavailable
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.PartialGradesExtraction
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SemesterResultsExtraction
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.dashboard.DashboardRedirectStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.dashboard.DashboardStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.login.LoginRedirectStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.login.LoginStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.partialgrades.PartialGradesQueryStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.prelogin.CookieStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsWithQueryStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SigaCredentialInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.dashboard.DashboardExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.periods.PeriodsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.prelogin.CookieExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults.DashboardSemesterResultsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults.SemesterResultsExtractor
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard.DashboardParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades.PartialGradesParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.periods.PeriodsParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.prelogin.CookieParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.semesterresults.SemesterResultsParser
import java.io.IOException

class SigaAcademicSystemGateway(
    private val extraction: SemesterResultsExtraction,
) : AcademicSystemGateway {

    override val institution = InstitutionCode.UDESC

    context(failure: Raise<AcademicSystemError>)
    override suspend fun fetch(credentials: AcademicSystemGateway.Credentials, scope: SyncScope): AcademicRecord {
        val output = try {
            extraction.extract(SemesterResultsExtractionInput(SigaCredentialInput(credentials.login, credentials.password), scope))
        } catch (e: IOException) {
            failure.raise(SigaUnavailable("SIGA did not answer: $e"))
        } catch (e: SigaFailure) {
            failure.raise(e.error)
        }
        return try {
            recordOf(output)
        } catch (e: IllegalArgumentException) {
            failure.raise(SigaLayoutChanged("SIGA showed data the domain rejects: ${e.message}"))
        }
    }

    private fun recordOf(output: SemesterResultsExtractionOutput): AcademicRecord {
        val periods = output.semesterResultsPeriod.map { AcademicPeriod.parse(it.period) to it.semesterResults }
        return AcademicRecord(
            studentName = output.studentName,
            periods = periods.map { (period, _) -> period },
            results = periods.flatMap { (period, results) -> results.map { resultOf(period, output.course, it) } },
        )
    }

    private fun resultOf(period: AcademicPeriod, course: String, result: SemesterResultOutput) = AcademicRecord.Result(
        offering = SubjectOffering(institution, period, course, result.groupName, result.subjectName, result.courseLoad),
        outcome = SemesterOutcome(result.finalGrade?.let(::Grade), result.absencesCount, result.attendancePercentage?.let(::Attendance), result.result),
        partialGrades = result.partialGrades?.let { partial ->
            PartialGrades(
                partial.assessments.map { Assessment(it.code, it.name, it.date, it.grade?.let(::Grade), it.classAverage?.let(::Grade)) },
                partial.average?.let(::Grade),
            )
        },
    )
}

fun udescSiga(siga: SigaConnector = SigaConnector()): AcademicSystemGateway = SigaAcademicSystemGateway(
    SemesterResultsExtraction(
        CookieExtractor(CookieStep()),
        DashboardExtractor(LoginStep(), LoginRedirectStep(), DashboardRedirectStep(), DashboardStep()),
        DashboardSemesterResultsExtractor(DashboardSemesterResultsStep()),
        PeriodsExtractor(SemesterResultsStep()),
        SemesterResultsExtractor(SemesterResultsWithQueryStep()),
        CookieParser(),
        DashboardParser(),
        PeriodsParser(),
        SemesterResultsParser(),
        PartialGradesExtraction(DashboardSemesterResultsStep(), SemesterResultsStep(), PartialGradesQueryStep(), DashboardParser(), PartialGradesParser()),
        siga,
    )
)
