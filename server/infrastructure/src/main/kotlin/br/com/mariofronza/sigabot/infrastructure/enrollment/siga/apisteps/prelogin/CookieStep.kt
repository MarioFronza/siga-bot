package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.prelogin

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class CookieStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        return connection.get("sigaSecurityG5")
            .updateViewState(extractorContext)
            .updateSessionId(extractorContext)
            .getBody()
    }
}
