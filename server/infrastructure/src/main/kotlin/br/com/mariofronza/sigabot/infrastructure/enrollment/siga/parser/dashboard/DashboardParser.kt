package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup

class DashboardParser {

    fun extractDashboardSemesterResultsUrl(responseContent: String): String = menuUrl(responseContent, SEMESTER_RESULTS_MENU)

    fun extractDashboardPartialGradesUrl(responseContent: String): String = menuUrl(responseContent, PARTIAL_GRADES_MENU)

    private fun menuUrl(responseContent: String, label: String): String = Ksoup.parse(responseContent)
        .select("li[id^=formMenu:menu_] > a")
        .firstOrNull { it.text().startsWith(label) }
        ?.attr("href")
        ?: throw SigaFailure.LayoutChanged("SIGA menu has no $label")

    fun extractSemesterResultsUrl(responseContent: String): String {
        val document = Ksoup.parse(responseContent)
        val input = document.requireElementById("formPrincipal:linkAbre")
        return input.attr("value")
    }

    fun extractStudentName(responseContent: String): String =
        Ksoup.parse(responseContent).expectFirst("#formMenu label.Fs16").text()

    companion object {
        const val SEMESTER_RESULTS_MENU = "Resultados Semestrais"
        const val PARTIAL_GRADES_MENU = "Consulta de Notas parciais"
    }
}
