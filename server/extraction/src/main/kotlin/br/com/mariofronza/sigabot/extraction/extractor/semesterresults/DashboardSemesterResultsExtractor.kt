package br.com.mariofronza.sigabot.extraction.extractor.semesterresults

import br.com.mariofronza.sigabot.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.extraction.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.extraction.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.extraction.extractor.ExtractorContext

class DashboardSemesterResultsExtractor(
    private val dashboardSemesterResultsStep: DashboardSemesterResultsStep
) {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return dashboardSemesterResultsStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
