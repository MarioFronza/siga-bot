package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.prelogin

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.prelogin.CookieStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class CookieExtractor(
    private val cookieStep: CookieStep
) {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return cookieStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
