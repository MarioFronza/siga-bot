package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.login

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step as Step1
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultsExtractionInput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class LoginStep : Step1() {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        extractSemesterResultsInput: SemesterResultsExtractionInput
    ): StepResponse {
        val cookie = "${extractorContext.headerSessionId}; cookie_mentorweb_consent_accepted=YES"

        val sigaCredential = extractSemesterResultsInput.sigaCredentialInput

        val body = mapOf(
            "javax.faces.partial.ajax" to "true",
            "javax.faces.source" to "loginForm:realizaLogin",
            "javax.faces.partial.execute" to "loginForm:realizaLogin",
            "javax.faces.partial.render" to "loginForm:realizaLogin",
            "loginForm:realizaLogin" to "loginForm:realizaLogin",
            "tipoLogin" to "PADRAO",
            "login" to sigaCredential.cpf,
            "senha" to sigaCredential.password,
            "mantemConectado" to "S",
            "loginForm" to "loginForm",
            "javax.faces.ViewState" to extractorContext.viewState,
            "csrfToken" to extractorContext.csrfToken,
        )

        return connection.post(extractorContext.url, cookie, body)
            .rejectWhenSentBackToLogin(sessionCookies = ETP_POSITION + 1)
            .updateEndpoint(extractorContext)
            .updateCookies(extractorContext, ettsPosition = 1, etpPosition = ETP_POSITION)
            .getBody()
    }

    companion object {
        private const val ETP_POSITION = 3
    }
}
