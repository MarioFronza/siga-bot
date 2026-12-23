package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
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
import org.slf4j.LoggerFactory
import java.io.IOException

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
    private val partialGradesExtraction: PartialGradesExtraction,
    private val siga: SigaConnector = SigaConnector(),
) {

    suspend fun extract(
        extractSemesterResultsInput: SemesterResultsExtractionInput,
    ): SemesterResultsExtractionOutput {
        val extractorContext = ExtractorContext()
        extractCookie(extractorContext)
        val dashboard = extractDashboard(extractorContext, extractSemesterResultsInput)
        val studentName = dashboardParser.extractStudentName(dashboard)
        val mentorWebSession = extractorContext.headerSessionId
        extractSemesterResultDashboard(extractorContext)
        val periods = extractPeriods(extractorContext)
        val periodsIdentified = selectPeriods(periods, extractSemesterResultsInput.scope)

        val semesterResultsOutput = periodsIdentified.map {
            extractSemesterResults(extractorContext, it)
        }

        val course = semesterResultsOutput.firstOrNull()?.course ?: throw SigaFailure.LayoutChanged("SIGA listed no periods")
        val partialGrades = extractPartialGrades(extractorContext, dashboard, mentorWebSession, semesterResultsOutput.map { it.period })

        return SemesterResultsExtractionOutput(
            studentName = studentName,
            course = course,
            semesterResultsPeriod = semesterResultsOutput.map { response ->
                val periodGrades = partialGrades[response.period]
                response.toSemesterResultsPeriod().let { period ->
                    period.copy(semesterResults = period.semesterResults.map {
                        it.copy(partialGrades = periodGrades?.let { grades -> matchPartialGrades(grades, period.period, it.subjectName) })
                    })
                }
            }
        )
    }

    private fun matchPartialGrades(grades: Map<String, PartialGradesOutput?>, period: String, subject: String): PartialGradesOutput? {
        val key = PartialGradesExtraction.subjectKey(subject)
        if (key !in grades) logger.warn("SIGA lists no partial grades subject named {} in {}", subject, period)
        return grades[key]
    }

    private suspend fun extractPartialGrades(
        extractorContext: ExtractorContext,
        dashboard: String,
        mentorWebSession: String,
        periods: List<String>,
    ): Map<String, Map<String, PartialGradesOutput?>> = try {
        partialGradesExtraction.extract(siga, extractorContext, dashboard, mentorWebSession, periods)
    } catch (e: IOException) {
        logger.warn("SIGA did not show the partial grades: {}", e.toString())
        emptyMap()
    } catch (e: SigaFailure) {
        logger.warn("SIGA did not show the partial grades: {}", e.message)
        emptyMap()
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
        return payload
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

    companion object {
        private val logger = LoggerFactory.getLogger(SemesterResultsExtraction::class.java)
    }
}
