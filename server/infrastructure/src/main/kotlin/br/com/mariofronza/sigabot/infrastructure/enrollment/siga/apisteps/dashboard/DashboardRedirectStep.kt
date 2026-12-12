package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.dashboard

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class DashboardRedirectStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        val cookie = extractorContext.headerSessionId

        val body = mapOf(
            "javax.faces.partial.ajax" to "true",
            "javax.faces.source" to "formRedirect:j_idt34",
            "javax.faces.partial.execute" to "formRedirect:j_idt34",
            "javax.faces.partial.render" to "@none",
            "formRedirect:j_idt34" to "formRedirect:j_idt34",
            "formRedirect" to "formRedirect",
            "javax.faces.ViewState" to extractorContext.viewState,
            "csrfToken" to extractorContext.csrfToken,
        )

        return connection.post("sigaSecurityG5/redirectApp.jsf", cookie, body)
            .updateEndpoint(extractorContext)
            .getBody()
    }
}
