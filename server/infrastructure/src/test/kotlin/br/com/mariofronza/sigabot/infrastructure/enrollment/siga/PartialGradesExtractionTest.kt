package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.partialgrades.PartialGradesQueryStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.DashboardSemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults.SemesterResultsStep
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.AssessmentRow
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.dashboard.DashboardParser
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades.PartialGradesParser
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.http.parseQueryString

class PartialGradesExtractionTest : FunSpec({

    val dashboard = """<ul><li id="formMenu:menu_4_6" role="menuitem"><a href="/sigaMentorWebG5/parciais"> Consulta de Notas parciais </a></li></ul>"""
    val menuPage = """<input id="formPrincipal:linkAbre" type="hidden" value="/siga/com/executaconsultapersonaliz.do?evento=executaConsulta&amp;id=3&amp;integEduApp=abc" />"""
    val form = """
        <input type="hidden" value="token-1" name="csrfToken" id="csrfToken"/>
        <select name="lPeriodoLetivo" id="lPeriodoLetivo"><option value="211">2026/1</option><option value="207">2025/2</option><option value="199">2024/1</option></select>
        <select name="lCurso" id="lCurso"><option value=""></option><option value="42" selected="selected">Engenharia de Software</option></select>
    """
    val subjects = mapOf(
        "211" to """<itens><disciplina><id>101</id><descricao>Banco de  Dados</descricao></disciplina><disciplina><id>102</id><descricao>Redes</descricao></disciplina></itens>""",
        "207" to """<itens><disciplina><id>103</id><descricao>Compiladores</descricao></disciplina></itens>""",
    )
    val grades = """
        <span id="resultado"><html><body><center><table class="delimitador">
        <tr><td class="cabecalho">Código da avaliação</td><td class="cabecalho">Nome da avaliação</td><td class="cabecalho">Data da avaliação</td><td class="cabecalho">Nota</td><td class="cabecalho">Média da turma</td></tr>
        <tr><td class="campo">T1</td><td class="campo">Trabalho 1</td><td class="campo">10/03/2026</td><td class="campo">7.0</td><td class="campo">7.5</td></tr>
        </table></center></body></html></span>
    """

    val gets = mutableListOf<Pair<String, String?>>()
    val posts = mutableListOf<Pair<Parameters, String?>>()
    val listings = mutableListOf<Pair<Parameters, String?>>()
    val siga = SigaConnector(engine = MockEngine { request ->
        val cookie = request.headers[HttpHeaders.Cookie]
        when {
            request.method == HttpMethod.Post && request.url.parameters["evento"] == "acaoComboGrupoUnidade" -> {
                val form = parseQueryString(String((request.body as OutgoingContent.ByteArrayContent).bytes()))
                listings += form to cookie
                subjects[form["valorSelecionado"]]?.let { respondOk(it) } ?: respondError(HttpStatusCode.InternalServerError)
            }
            request.method == HttpMethod.Post -> {
                val form = parseQueryString(String((request.body as OutgoingContent.ByteArrayContent).bytes()))
                posts += form to cookie
                if (form["lDisciplina"] in setOf("101", "103")) respondOk(grades) else respondError(HttpStatusCode.InternalServerError)
            }
            request.url.encodedPath == "/sigaMentorWebG5/parciais" -> respondOk(menuPage).also { gets += "menu" to cookie }
            else -> respond(form, HttpStatusCode.OK, headersOf(HttpHeaders.SetCookie, "JSESSIONID=legacy-2; Path=/siga"))
                .also { gets += request.url.parameters["integEduApp"].orEmpty() to cookie }
        }
    })
    val extraction = PartialGradesExtraction(
        DashboardSemesterResultsStep(), SemesterResultsStep(), PartialGradesQueryStep(), DashboardParser(), PartialGradesParser(),
    )

    fun context() = ExtractorContext(headerSessionId = "JSESSIONID=legacy-1", etts = "etts=1")

    beforeTest {
        gets.clear()
        posts.clear()
        listings.clear()
    }

    test("queries each subject of every synced period and keys the grades by period and subject, null when SIGA failed") {
        val result = extraction.extract(siga, context(), dashboard, mentorWebSession = "JSESSIONID=mentor", periods = listOf("2026/1", "2025/2"))

        val graded = PartialGradesOutput(listOf(AssessmentRow("T1", "Trabalho 1", java.time.LocalDate.of(2026, 3, 10), 7.0, 7.5)), null)
        result shouldBe mapOf(
            "2026/1" to mapOf("banco de dados" to graded, "redes" to null),
            "2025/2" to mapOf("compiladores" to graded),
        )
    }

    test("lists the subjects of each period before querying them") {
        extraction.extract(siga, context(), dashboard, mentorWebSession = "JSESSIONID=mentor", periods = listOf("2026/1", "2025/2"))

        val (listing, cookie) = listings.first()
        cookie shouldBe "JSESSIONID=legacy-2; ECS=S; etts=1"
        listing["comboSel"] shouldBe "perLet"
        listing["valorCursoAux"] shouldBe "42"
        listings.map { it.first["valorSelecionado"] } shouldBe listOf("211", "207")
        posts.map { it.first["lPeriodoLetivo"] to it.first["lDisciplina"] } shouldBe listOf("211" to "101", "211" to "102", "207" to "103")
    }

    test("opens the query with the dashboard session and posts it with the legacy session") {
        extraction.extract(siga, context(), dashboard, mentorWebSession = "JSESSIONID=mentor", periods = listOf("2026/1"))

        gets shouldBe listOf("menu" to "JSESSIONID=mentor; ECS=S; etts=1", "abc" to "JSESSIONID=legacy-1; ECS=S; etts=1")
        val (form, cookie) = posts.first()
        cookie shouldBe "JSESSIONID=legacy-2; ECS=S; etts=1"
        form["csrfToken"] shouldBe "token-1"
        form["idConsulta"] shouldBe "3"
        form["evento"] shouldBe "Executar Consulta"
        form["modoPlc"] shouldBe "consultaPlc"
        form["lCurso"] shouldBe "42"
    }

    test("skips a period whose subjects SIGA does not list") {
        val result = extraction.extract(siga, context(), dashboard, mentorWebSession = "JSESSIONID=mentor", periods = listOf("2026/1", "2024/1"))

        result.keys shouldBe setOf("2026/1")
    }

    test("queries nothing for periods the form does not offer") {
        extraction.extract(siga, context(), dashboard, mentorWebSession = "JSESSIONID=mentor", periods = listOf("2019/1")).shouldBeEmpty()

        listings.shouldBeEmpty()
        posts.shouldBeEmpty()
    }
})
