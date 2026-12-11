package br.com.mariofronza.sigabot.infrastructure.extraction.extractor.dashboard

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.dashboard.DashboardRedirectStep
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.dashboard.DashboardStep
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.login.LoginRedirectStep
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.login.LoginStep
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class DashboardExtractor(
    private val loginStep: LoginStep,
    private val loginRedirectStep: LoginRedirectStep,
    private val dashboardRedirectStep: DashboardRedirectStep,
    private val dashboardStep: DashboardStep
) {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        extractSemesterResultsInput: SemesterResultsExtractionInput
    ): StepResponse {
        loginStep.execute(connection, extractorContext, extractSemesterResultsInput).also {
            if (it is StepError) return it
        }

        loginRedirectStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }

        dashboardRedirectStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }

        return dashboardStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
