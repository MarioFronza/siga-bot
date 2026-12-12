package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.semesterresults

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.extractor.ExtractorContext

class SemesterResultsWithQueryStep : Step() {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        periodIdentified: String
    ): StepResponse {
        val cookie = "${extractorContext.headerSessionId}; ECS=S; ${extractorContext.etts}"

        val body = mapOf(
            "lookupCorrentePlc" to "",
            "navSetaFocoPlc" to "",
            "modoPlc" to "consultaPlc",
            "detCorrPlc" to "",
            "indExcDetPlc" to "",
            "evento" to "Executar Consulta",
            "lPeriodoLetivo" to periodIdentified,
            "lCurso" to "",
            "estadoJanelaimportacao" to "fecha",
            "caracterSep" to "",
            "idConsulta" to "2",
            "exibecomp" to "N",
            "exibeComboPerLet" to "S",
            "nomeArquivoPdf" to ""
        )

        return connection.post("siga/com/executaconsultapersonaliz.do", cookie, body)
            .getBody()
    }
}
