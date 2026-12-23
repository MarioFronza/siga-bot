package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.partialgrades

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser.partialgrades.PartialGradesParser.PartialGradesQuery

class PartialGradesQueryStep : Step() {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        query: PartialGradesQuery,
        subjectId: String,
    ): StepResponse {
        val cookie = "${extractorContext.headerSessionId}; ECS=S; ${extractorContext.etts}"

        val body = query.fields + mapOf(
            "evento" to "Executar Consulta",
            "modoPlc" to "consultaPlc",
            "lPeriodoLetivo" to query.periodId,
            "lCurso" to query.courseId,
            "lDisciplina" to subjectId,
            "idConsulta" to "3",
        )

        return connection.post("siga/com/executaconsultapersonaliz.do", cookie, body)
            .getBody()
    }
}
