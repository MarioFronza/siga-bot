package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionOutput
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

class SemesterResultsExtraction(
    private val cookieExtractor: CookieExtractor,
    private val dashboardExtractor: DashboardExtractor,
    private val dashboardSemesterResultsExtractor: DashboardSemesterResultsExtractor,
    private val periodsExtractor: PeriodsExtractor,
    private val semesterResultsExtractor: SemesterResultsExtractor,
    private val cookieParser: CookieParser,
    private val dashboardParser: DashboardParser,
    private val periodsParser: PeriodsParser,
    private val semesterResultsParser: SemesterResultsParser,
    private val siga: SigaConnector = SigaConnector(),
) {

    suspend fun extract(
        extractSemesterResultsInput: SemesterResultsExtractionInput,
    ): SemesterResultsExtractionOutput {
        val extractorContext = ExtractorContext()
        extractCookie(extractorContext)
        val studentName = extractDashboard(extractorContext, extractSemesterResultsInput)
        extractSemesterResultDashboard(extractorContext)
        val periods = extractPeriods(extractorContext)
        val periodsIdentified = selectPeriods(periods, extractSemesterResultsInput.scope)

        val semesterResultsOutput = periodsIdentified.map {
            extractSemesterResults(extractorContext, it)
        }

        return SemesterResultsExtractionOutput(
            studentName = studentName,
            course = semesterResultsOutput.firstOrNull()?.course ?: throw SigaFailure.LayoutChanged("SIGA listed no periods"),
            semesterResultsPeriod = semesterResultsOutput.map { it.toSemesterResultsPeriod() }
        )
    }

    private suspend fun extractCookie(extractorContext: ExtractorContext) {
        extractorContext.url = when (val response = cookieExtractor.execute(siga, extractorContext)) {
            is StepResponse.StepSuccess<*> -> {
                cookieParser.extractAction(response.payload.toString())
            }
            else -> throw SigaFailure.Unavailable("SIGA did not open a session")
        }
    }

    private suspend fun extractDashboard(
        extractorContext: ExtractorContext,
        extractSemesterResultsInput: SemesterResultsExtractionInput): String {
        val payload = when (val response =
            dashboardExtractor.execute(siga, extractorContext, extractSemesterResultsInput)) {
            is StepResponse.StepSuccess<*> -> {
                response.payload.toString()
            }
            else -> throw SigaFailure.Unavailable("SIGA did not answer the login")
        }
        extractorContext.url = dashboardParser.extractDashboardSemesterResultsUrl(payload)
        return dashboardParser.extractStudentName(payload)
    }

    private suspend fun extractSemesterResultDashboard(extractorContext: ExtractorContext) {
        extractorContext.url =
            when (val response =
                dashboardSemesterResultsExtractor.execute(siga, extractorContext)) {
                is StepResponse.StepSuccess<*> -> {
                    dashboardParser.extractSemesterResultsUrl(response.payload.toString())
                }
                else -> throw SigaFailure.Unavailable("SIGA did not open the semester results")
            }
    }

    private suspend fun extractPeriods(extractorContext: ExtractorContext): Map<String, String> {
        return when (val response =
            periodsExtractor.execute(siga, extractorContext)) {
            is StepResponse.StepSuccess<*> -> {
                periodsParser.extractPeriods(response.payload.toString())
            }
            else -> throw SigaFailure.Unavailable("SIGA did not list the periods")
        }
    }

    private suspend fun extractSemesterResults(
        extractorContext: ExtractorContext,
        periodIdentified: String
    ): SemesterResultsParser.SemesterResultsResponse {
        return when (val response =
            semesterResultsExtractor.execute(siga, extractorContext, periodIdentified)) {
            is StepResponse.StepSuccess<*> -> {
                semesterResultsParser.extractSemesterResults(response.payload.toString(), periodIdentified)
            }
            else -> throw SigaFailure.Unavailable("SIGA did not answer the period $periodIdentified")
        }
    }

}
