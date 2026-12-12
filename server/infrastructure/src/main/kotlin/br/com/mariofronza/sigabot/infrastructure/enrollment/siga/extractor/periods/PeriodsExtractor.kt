package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.periods

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class PeriodsExtractor(
    private val semesterResultsStep: SemesterResultsStep,
) {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
    ): StepResponse {
        return semesterResultsStep.execute(connection, extractorContext).also {
            if (it is StepResponse.StepError) return it
        }
    }
}
