package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsWithQueryStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class SemesterResultsExtractor(
    private val semesterResultsWithQueryStep: SemesterResultsWithQueryStep
) {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        periodIdentified: String
    ): StepResponse {
        return semesterResultsWithQueryStep.execute(connection, extractorContext, periodIdentified).also {
            if (it is StepError) return it
        }
    }
}
