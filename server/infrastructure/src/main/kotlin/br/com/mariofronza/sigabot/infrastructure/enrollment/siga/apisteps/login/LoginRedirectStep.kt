package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.login

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class LoginRedirectStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        val cookie = extractorContext.headerSessionId

        return connection.get(extractorContext.url, cookie)
            .updateViewState(extractorContext)
            .getBody()
    }
}
