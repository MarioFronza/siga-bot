package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.semesterresults

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.SemesterResultPeriod
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.requireElementById
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element

class SemesterResultsParser {

    fun extractSemesterResults(responseContent: String, periodIdentified: String): SemesterResultsResponse {
        val document = Ksoup.parse(responseContent)
        val termSelect = document.requireElementById("lPeriodoLetivo")
        val courseSelect = document.requireElementById("lCurso")
        val resultSpan = document.requireElementById("resultado")

        return SemesterResultsResponse(
            period = extractPeriod(termSelect, periodIdentified),
            course = extractCourse(courseSelect),
            semesterResults = extractSemesterResults(resultSpan)
        )
    }

    private fun extractPeriod(termSelect: Element, periodIdentified: String): String {
        val firstTerm = termSelect.getElementsByAttributeValue("value", periodIdentified)
        return firstTerm.text()
    }

    private fun extractCourse(courseSelect: Element): String {
        val secondItem = courseSelect.child(1)
        return secondItem.text()
    }

    private fun extractSemesterResults(resultSpan: Element): MutableList<SemesterResult> {
        val table = resultSpan.selectFirst("center > table.delimitador > tbody")
            ?: throw SigaFailure.LayoutChanged("SIGA results have no table")
        val semesterResults = mutableListOf<SemesterResult>()
        table.children().mapIndexed { index, row ->
            if (row.childrenSize() == 10 && index != 0) {
                semesterResults.add(extractSemesterResultsData(row))
            }
        }
        return semesterResults
    }

    private fun extractSemesterResultsData(subjectRow: Element): SemesterResult {
        val subjectName = subjectRow.child(0).text()
        val groupName = subjectRow.child(1).text()
        val finalGrade = subjectRow.child(2).text().replace(",", ".").toDoubleOrNull()
        val courseLoad = subjectRow.child(5).text().toInt()
        val absencesCount = try {
            subjectRow.child(7).text().toInt()
        } catch (e: Exception) {
            0
        }
        val attendancePercentage = subjectRow.child(8).text().replace(",", ".").toDoubleOrNull()
        val result = subjectRow.child(9).text()
        return SemesterResult(
            subjectName = subjectName,
            groupName = groupName,
            finalGrade = finalGrade,
            courseLoad = courseLoad,
            absencesCount = absencesCount,
            attendancePercentage = attendancePercentage,
            result
        )
    }

    data class SemesterResultsResponse(
        val period: String,
        val semesterResults: List<SemesterResult>,
        val course: String
    ) {
        fun toSemesterResultsPeriod() = SemesterResultPeriod(
            period = period,
            semesterResults = semesterResults.map { it.toSemesterResultOutput() }
        )
    }

    data class SemesterResult(
        val subjectName: String,
        val groupName: String,
        val finalGrade: Double?,
        val courseLoad: Int,
        val absencesCount: Int,
        val attendancePercentage: Double?,
        val result: String,
    ) {
        fun toSemesterResultOutput() = SemesterResultOutput(
            subjectName = subjectName,
            groupName = groupName,
            finalGrade = finalGrade,
            courseLoad = courseLoad,
            absencesCount = absencesCount,
            attendancePercentage = attendancePercentage,
            result = result
        )
    }
}
