package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.prelogin

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup

class CookieParser {

    fun extractAction(responseContent: String): String {
        val document = Ksoup.parse(responseContent)
        val form = document.requireElementById("controleSessao")
        return form.attr("action")
    }
}
