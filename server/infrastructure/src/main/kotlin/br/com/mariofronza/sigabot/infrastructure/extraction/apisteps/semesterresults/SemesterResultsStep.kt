package br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.semesterresults

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.Step
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class SemesterResultsStep : Step() {

    suspend fun execute(connection: SigaConnector, extractorContext: ExtractorContext): StepResponse {
        val cookie = "${extractorContext.headerSessionId}; ECS=S; ${extractorContext.etts}"

        return connection.get(extractorContext.url, cookie)
            .updateSessionId(extractorContext, position = 0)
            .getBody()
    }
}
