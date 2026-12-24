package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.partialgrades.PartialGradesQueryStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard.DashboardParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades.PartialGradesParser
import org.slf4j.LoggerFactory
import java.io.IOException
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput

class PartialGradesExtraction(
    private val dashboardStep: DashboardSemesterResultsStep,
    private val queryFormStep: SemesterResultsStep,
    private val queryStep: PartialGradesQueryStep,
    private val dashboardParser: DashboardParser,
    private val parser: PartialGradesParser,
) {

    suspend fun extract(
        siga: SigaConnector,
        extractorContext: ExtractorContext,
        dashboard: String,
        mentorWebSession: String,
        periods: Collection<String>,
    ): Map<String, Map<String, PartialGradesOutput?>> {
        val legacySession = extractorContext.headerSessionId
        extractorContext.headerSessionId = mentorWebSession
        extractorContext.url = dashboardParser.extractDashboardPartialGradesUrl(dashboard)
        extractorContext.url = dashboardParser.extractSemesterResultsUrl(dashboardStep.execute(siga, extractorContext).payload())
        extractorContext.headerSessionId = legacySession
        val query = parser.extractForm(queryFormStep.execute(siga, extractorContext).payload())

        return query.periods.filterKeys { it in periods }.mapNotNull { (period, periodId) ->
            subjects(siga, extractorContext, query, period, periodId)?.let { period to periodGrades(siga, extractorContext, query, periodId, it) }
        }.toMap()
    }

    private suspend fun subjects(
        siga: SigaConnector,
        extractorContext: ExtractorContext,
        query: PartialGradesParser.PartialGradesQuery,
        period: String,
        periodId: String,
    ): Map<String, String>? = try {
        parser.extractSubjects(queryStep.subjects(siga, extractorContext, query, periodId).payload())
    } catch (e: IOException) {
        logger.warn("SIGA did not list the subjects of {}: {}", period, e.toString())
        null
    } catch (e: SigaFailure) {
        logger.warn("SIGA did not list the subjects of {}: {}", period, e.message)
        null
    }

    private suspend fun periodGrades(
        siga: SigaConnector,
        extractorContext: ExtractorContext,
        query: PartialGradesParser.PartialGradesQuery,
        periodId: String,
        subjects: Map<String, String>,
    ): Map<String, PartialGradesOutput?> {
        subjects.keys.groupBy(::subjectKey).filterValues { it.size > 1 }.forEach { (key, names) ->
            logger.warn("SIGA lists {} subjects named {}, only the last keeps its partial grades: {}", names.size, key, names)
        }
        return subjects.map { (subject, id) ->
            subjectKey(subject) to try {
                parser.extractPartialGrades(queryStep.execute(siga, extractorContext, query, periodId, id).payload())
            } catch (e: IOException) {
                logger.warn("SIGA did not answer the partial grades of {}: {}", subject, e.toString())
                null
            } catch (e: SigaFailure) {
                logger.warn("SIGA did not answer the partial grades of {}: {}", subject, e.message)
                null
            }
        }.toMap()
    }

    private fun StepResponse.payload(): String = when (this) {
        is StepResponse.StepSuccess<*> -> payload.toString()
        is StepResponse.StepError -> throw SigaFailure.Unavailable(errorMessage)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(PartialGradesExtraction::class.java)

        fun subjectKey(subject: String) = subject.trim().replace(Regex("\\s+"), " ").lowercase()
    }
}
