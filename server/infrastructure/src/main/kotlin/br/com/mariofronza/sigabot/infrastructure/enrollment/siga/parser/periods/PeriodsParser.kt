package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.periods

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup

class PeriodsParser {

    fun extractPeriods(responseContent: String): Map<String, String> {
        val document = Ksoup.parse(responseContent)
        val periodsSelect = document.requireElementById("lPeriodoLetivo")
        val periods = periodsSelect.getElementsByAttribute("value")
        val periodMap = mutableMapOf<String, String>()
        periods.map {
            periodMap[it.text()] = it.attr("value")
        }
        return periodMap.filter { it.key != "Extensão" }
    }
}
