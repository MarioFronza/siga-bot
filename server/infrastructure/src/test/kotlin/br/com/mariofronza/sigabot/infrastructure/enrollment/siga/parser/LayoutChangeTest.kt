package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard.DashboardParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades.PartialGradesParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.periods.PeriodsParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.prelogin.CookieParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.semesterresults.SemesterResultsParser
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.string.shouldContain

class LayoutChangeTest : FunSpec({

    val unknownPage = "<html><body><p>Página nova</p></body></html>"

    test("reports a layout change when the semester results link is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { DashboardParser().extractSemesterResultsUrl(unknownPage) }
            .message shouldContain "formPrincipal:linkAbre"
    }

    test("reports a layout change when the period list is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { PeriodsParser().extractPeriods(unknownPage) }
    }

    test("reports a layout change when the session form is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { CookieParser().extractAction(unknownPage) }
    }

    test("reports a layout change when the semester results are missing") {
        shouldThrow<SigaFailure.LayoutChanged> { SemesterResultsParser().extractSemesterResults(unknownPage, "1") }
    }

    test("reports a layout change when the results table is missing") {
        val withoutTable = """
            <select id="lPeriodoLetivo"><option value="1">2026/1</option></select>
            <select id="lCurso"><option>-</option><option>ESO</option></select>
            <span id="resultado"></span>
        """

        shouldThrow<SigaFailure.LayoutChanged> { SemesterResultsParser().extractSemesterResults(withoutTable, "1") }
    }

    test("reports a layout change when the partial grades menu is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { DashboardParser().extractDashboardPartialGradesUrl(unknownPage) }
    }

    test("reports a layout change when the partial grades query form is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { PartialGradesParser().extractForm(unknownPage) }
    }

    test("reports a layout change when the partial grades are missing") {
        shouldThrow<SigaFailure.LayoutChanged> { PartialGradesParser().extractPartialGrades(unknownPage) }
    }

    test("reports a layout change when the partial grades table is missing") {
        shouldThrow<SigaFailure.LayoutChanged> { PartialGradesParser().extractPartialGrades("""<span id="resultado"></span>""") }
    }
})
