package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.prelogin

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import org.jsoup.Jsoup

class CookieParser {

    fun extractAction(responseContent: String): String {
        val document = Jsoup.parse(responseContent)
        val form = document.requireElementById("controleSessao")
        return form.attr("action")
    }
}
