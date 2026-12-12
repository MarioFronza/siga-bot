package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.semesterresults

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class DashboardSemesterResultsExtractor(
    private val dashboardSemesterResultsStep: DashboardSemesterResultsStep
) {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return dashboardSemesterResultsStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
