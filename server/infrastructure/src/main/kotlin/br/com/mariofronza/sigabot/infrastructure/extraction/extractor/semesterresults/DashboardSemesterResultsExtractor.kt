package br.com.mariofronza.sigabot.infrastructure.extraction.extractor.semesterresults

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class DashboardSemesterResultsExtractor(
    private val dashboardSemesterResultsStep: DashboardSemesterResultsStep
) {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return dashboardSemesterResultsStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
