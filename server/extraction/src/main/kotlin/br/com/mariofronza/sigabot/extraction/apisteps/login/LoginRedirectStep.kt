package br.com.mariofronza.sigabot.extraction.apisteps.login

import br.com.mariofronza.sigabot.extraction.apisteps.Step
import br.com.mariofronza.sigabot.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.extraction.extractor.ExtractorContext

class LoginRedirectStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        val cookie = extractorContext.headerSessionId

        return connection.get(extractorContext.url, cookie)
            .updateViewState(extractorContext)
            .getBody()
    }
}
