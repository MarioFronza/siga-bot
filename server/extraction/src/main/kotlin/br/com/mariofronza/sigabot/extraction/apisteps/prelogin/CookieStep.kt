package br.com.mariofronza.sigabot.extraction.apisteps.prelogin

import br.com.mariofronza.sigabot.extraction.apisteps.Step
import br.com.mariofronza.sigabot.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.extraction.extractor.ExtractorContext

class CookieStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return connection.get("sigaSecurityG5")
            .updateViewState(extractorContext)
            .updateSessionId(extractorContext)
            .getBody()
    }
}
