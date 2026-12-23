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

/**
 * Reads the "Consulta de Notas parciais" of the period its query form opens on, which is the latest one.
 * SIGA answers one subject per query. A subject it fails to answer is left out, so its stored grades stay.
 */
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
    ): Map<String, Map<String, PartialGradesOutput>> {
        val legacySession = extractorContext.headerSessionId
        extractorContext.headerSessionId = mentorWebSession
        extractorContext.url = dashboardParser.extractDashboardPartialGradesUrl(dashboard)
        extractorContext.url = dashboardParser.extractSemesterResultsUrl(dashboardStep.execute(siga, extractorContext).payload())
        extractorContext.headerSessionId = legacySession
        val query = parser.extractForm(queryFormStep.execute(siga, extractorContext).payload())
        if (query.period !in periods) return emptyMap()

        val grades = query.subjects.mapNotNull { (subject, id) ->
            try {
                subjectKey(subject) to parser.extractPartialGrades(queryStep.execute(siga, extractorContext, query, id).payload())
            } catch (e: IOException) {
                logger.warn("SIGA did not answer the partial grades of {}: {}", subject, e.toString())
                null
            } catch (e: SigaFailure) {
                logger.warn("SIGA did not answer the partial grades of {}: {}", subject, e.message)
                null
            }
        }
        return mapOf(query.period to grades.toMap())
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
