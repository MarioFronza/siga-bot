package br.com.mariofronza.sigabot.infrastructure.extraction.parser.prelogin

import br.com.mariofronza.sigabot.infrastructure.extraction.parser.requireElementById
import org.jsoup.Jsoup

class CookieParser {

    fun extractAction(responseContent: String): String {
        val document = Jsoup.parse(responseContent)
        val form = document.requireElementById("controleSessao")
        return form.attr("action")
    }
}
