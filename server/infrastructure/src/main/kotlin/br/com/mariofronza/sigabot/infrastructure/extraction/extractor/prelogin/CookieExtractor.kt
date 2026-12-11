package br.com.mariofronza.sigabot.infrastructure.extraction.extractor.prelogin

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.prelogin.CookieStep
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class CookieExtractor(
    private val cookieStep: CookieStep
) {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return cookieStep.execute(connection, extractorContext).also {
            if (it is StepError) return it
        }
    }
}
