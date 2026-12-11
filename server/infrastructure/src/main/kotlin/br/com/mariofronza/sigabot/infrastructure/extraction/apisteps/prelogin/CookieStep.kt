package br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.prelogin

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class CookieStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return connection.get("sigaSecurityG5")
            .updateViewState(extractorContext)
            .updateSessionId(extractorContext)
            .getBody()
    }
}
