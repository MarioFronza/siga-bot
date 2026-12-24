package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse.StepSuccess
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import com.fleeksoft.ksoup.Ksoup

abstract class Step {

    fun SigaResponse.getBody(): StepResponse = when {
        !isSuccessful -> StepError("SIGA answered $status")
        body.isEmpty() -> throw SigaFailure.LayoutChanged("SIGA answered $status without a body")
        else -> StepSuccess(body)
    }

    fun SigaResponse.rejectWhenSentBackToLogin(sessionCookies: Int): SigaResponse {
        if (!isSuccessful) return this
        val redirect = Ksoup.parse(body).getElementsByTag("redirect").attr("url")
        val openedSession = setCookies.size >= sessionCookies
        if (!openedSession && redirect.substringBefore("?").endsWith(LOGIN_PAGE)) throw SigaFailure.CredentialRejected()
        return this
    }

    fun SigaResponse.updateViewState(extractorContext: ExtractorContext): SigaResponse {
        if (isSuccessful) {
            val document = Ksoup.parse(body)
            val viewStateInput = document.getElementById("j_id1:javax.faces.ViewState:0")

            if (viewStateInput != null) {
                extractorContext.viewState = viewStateInput.attr("value")
            }

            document.getElementById("csrfToken")?.let { extractorContext.csrfToken = it.attr("value") }
        }
        return this
    }

    fun SigaResponse.updateSessionId(extractorContext: ExtractorContext, position: Int = 1): SigaResponse {
        if (isSuccessful) {
            setCookies.getOrNull(position)?.takeIf { it.startsWith("JSESSIONID=") }?.let { extractorContext.headerSessionId = it.split(";").first() }
        }
        return this
    }

    fun SigaResponse.updateCookies(
        extractorContext: ExtractorContext,
        ettsPosition: Int = 0,
        etpPosition: Int = 2
    ): SigaResponse {
        if (isSuccessful) {
            extractorContext.etts = setCookies[ettsPosition].split(";").first()
            extractorContext.etp = setCookies[etpPosition].split(";").first()
        }
        return this
    }

    fun SigaResponse.updateEndpoint(extractorContext: ExtractorContext): SigaResponse {
        if (isSuccessful) {
            val url = Ksoup.parse(body).getElementsByTag("redirect").attr("url")
            extractorContext.url = url.substringAfter(BASE_URL)
        }
        return this
    }

    companion object {
        const val BASE_URL = "https://siga.udesc.br/"
        private const val LOGIN_PAGE = "sigaSecurityG5/login.jsf"
    }
}
