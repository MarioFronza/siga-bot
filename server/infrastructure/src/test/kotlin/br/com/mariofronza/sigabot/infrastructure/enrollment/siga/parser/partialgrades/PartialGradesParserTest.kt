package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.AssessmentRow
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto.PartialGradesOutput
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.maps.shouldContainAll
import io.kotest.matchers.shouldBe
import java.time.LocalDate

class PartialGradesParserTest : FunSpec({

    val form = """
        <form name="executaconsultapersonalizForm" method="post" action="/siga/com/executaconsultapersonaliz.do;jsessionid=X">
        <input type="hidden" value="token-1" name="csrfToken" id="csrfToken"/>
        <input type="hidden" id="opcaoAtalhoCampoId" />
        <input type="hidden" name="modoPlc" value="consultaPlc">
        <input type="hidden" id="idConsulta" name="idConsulta" value="3" />
        <select name="lPeriodoLetivo" id="lPeriodoLetivo"><option value="211">2026/1</option> <option value="207">2025/2</option></select>
        <select name="lCurso" id="lCurso"><option value="">&nbsp;</option> <option value="42" selected="selected">Engenharia de Software</option></select>
        <select name="lDisciplina" id="lDisciplina"><option value="101" selected="selected">Banco de Dados</option> <option value="102">Ética, Computador e Sociedade</option></select>
        </form>
    """

    fun result(vararg rows: String) = """
        <span id="resultado"><html><body><center><table class="delimitador" cellspacing="0" cellpadding="0" border="0" width="100%" style="">
        <tr ><td class="cabecalho"><p align="left">Código da avaliação</p></td><td class="cabecalho"><p align="left">Nome da avaliação</p></td><td class="cabecalho"><p align="left">Data da avaliação</p></td><td class="cabecalho"><p align="left">Nota</p></td><td class="cabecalho"><p align="left">Média da turma</p></td></tr>
        ${rows.joinToString("")}
        </table></center></body></html></span>
    """

    val gradedRows = arrayOf(
        """<tr class="linhapar"><td class="campo" align="left" >T1</td><td class="campo" align="left" >Trabalho 1</td><td class="campo" align="center" >10/03/2026</td><td class="campo" align="left" >7.0</td><td class="campo" align="left" >7.5</td></tr>""",
        """<tr class="linhaimpar"><td class="campo" align="left" >P1</td><td class="campo" align="left" >Prova 1</td><td class="campo" align="center" ></td><td class="campo" align="left" ></td><td class="campo" align="left" ></td></tr>""",
        """<tr class="linhapar"><td class="campo"><p align="center"></td><td class="campo" align="left" >Média Parcial</td><td class="campo"><p align="center"></td><td class="campo" align="left" >7,0</td><td class="campo" align="left" >7.5</td></tr>""",
        """<tr><td class="titulo destaque1" colspan="7">A consulta exibe apenas os 200 primeiros resultados da pesquisa.&nbsp;Total de registros: 3</td></tr>""",
    )

    test("reads the course and the periods the query form offers") {
        val query = PartialGradesParser().extractForm(form)

        query.courseId shouldBe "42"
        query.periods shouldBe mapOf("2026/1" to "211", "2025/2" to "207")
    }

    test("reads the subjects SIGA lists for a period") {
        val subjects = """<?xml version="1.0" encoding="ISO-8859-1"?><itens><comboSelecionada>perLet</comboSelecionada><valorSelecionado>191</valorSelecionado><curso><id>42</id><nome>Engenharia de Software</nome></curso><disciplina><id>7380</id><descricao>Arquitetura de Software</descricao></disciplina><disciplina><id>7389</id><descricao>Qualidade de Software</descricao></disciplina></itens>"""

        PartialGradesParser().extractSubjects(subjects) shouldBe mapOf("Arquitetura de Software" to "7380", "Qualidade de Software" to "7389")
    }

    test("keeps the hidden fields the form posts back") {
        PartialGradesParser().extractForm(form).fields shouldContainAll mapOf("csrfToken" to "token-1", "modoPlc" to "consultaPlc", "idConsulta" to "3")
    }

    test("reads each assessment and the partial average") {
        PartialGradesParser().extractPartialGrades(result(*gradedRows)) shouldBe PartialGradesOutput(
            assessments = listOf(
                AssessmentRow("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), 7.0, 7.5),
                AssessmentRow("P1", "Prova 1", null, null, null),
            ),
            average = 7.0,
        )
    }

    test("reads a subject without assessments as empty") {
        val empty = result() + """<div class="titulo" style="background-color: red;color: white;">Nenhum item encontrado</div>"""

        PartialGradesParser().extractPartialGrades(empty) shouldBe PartialGradesOutput(emptyList(), average = null)
    }
})
