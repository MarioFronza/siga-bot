package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup

class DashboardParser {

    fun extractDashboardSemesterResultsUrl(responseContent: String): String = Ksoup.parse(responseContent)
        .select("li[id^=formMenu:menu_] > a")
        .first { it.text().startsWith(SEMESTER_RESULTS_MENU) }
        .attr("href")

    fun extractSemesterResultsUrl(responseContent: String): String {
        val document = Ksoup.parse(responseContent)
        val input = document.requireElementById("formPrincipal:linkAbre")
        return input.attr("value")
    }

    fun extractStudentName(responseContent: String): String =
        Ksoup.parse(responseContent).expectFirst("#formMenu label.Fs16").text()

    companion object {
        const val SEMESTER_RESULTS_MENU = "Resultados Semestrais"
    }
}
