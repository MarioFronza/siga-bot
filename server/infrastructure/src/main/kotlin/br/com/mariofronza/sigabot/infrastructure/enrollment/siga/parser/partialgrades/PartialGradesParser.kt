package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.AssessmentRow
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PartialGradesParser {

    fun extractForm(responseContent: String): PartialGradesQuery {
        val document = Ksoup.parse(responseContent)
        val period = document.requireElementById("lPeriodoLetivo").chosenOption()
        return PartialGradesQuery(
            period = period.text(),
            periodId = period.attr("value"),
            courseId = document.requireElementById("lCurso").chosenOption().attr("value"),
            subjects = document.requireElementById("lDisciplina").options().associate { it.text() to it.attr("value") },
            fields = document.select("input[type=hidden][name]").associate { it.attr("name") to it.attr("value") },
        )
    }

    fun extractPartialGrades(responseContent: String): PartialGradesOutput {
        val table = Ksoup.parse(responseContent).requireElementById("resultado").selectFirst("table.delimitador")
            ?: throw SigaFailure.LayoutChanged("SIGA partial grades have no table")
        val rows = table.select("tr").filter { it.select("td.campo").size == COLUMNS }
        val (averages, assessments) = rows.partition { it.child(1).text() == PARTIAL_AVERAGE }
        return PartialGradesOutput(
            assessments = assessments.map {
                AssessmentRow(
                    code = it.child(0).text(),
                    name = it.child(1).text(),
                    date = runCatching { LocalDate.parse(it.child(2).text(), DATE) }.getOrNull(),
                    grade = it.child(3).number(),
                    classAverage = it.child(4).number(),
                )
            },
            average = averages.firstOrNull()?.child(3)?.number(),
        )
    }

    private fun Element.options() = select("option").filter { it.attr("value").isNotBlank() }

    private fun Element.chosenOption() = selectFirst("option[selected]")?.takeIf { it.attr("value").isNotBlank() }
        ?: options().firstOrNull()
        ?: throw SigaFailure.LayoutChanged("SIGA partial grades form offers no #${id()}")

    private fun Element.number() = text().replace(",", ".").toDoubleOrNull()

    data class PartialGradesQuery(
        val period: String,
        val periodId: String,
        val courseId: String,
        val subjects: Map<String, String>,
        val fields: Map<String, String>,
    )

    companion object {
        private const val COLUMNS = 5
        private const val PARTIAL_AVERAGE = "Média Parcial"
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }
}
