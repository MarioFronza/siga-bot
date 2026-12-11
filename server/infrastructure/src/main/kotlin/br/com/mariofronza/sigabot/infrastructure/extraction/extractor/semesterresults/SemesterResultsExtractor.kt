package br.com.mariofronza.sigabot.infrastructure.extraction.extractor.semesterresults

import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.StepResponse.StepError
import br.com.mariofronza.sigabot.infrastructure.extraction.apisteps.semesterresults.SemesterResultsWithQueryStep
import br.com.mariofronza.sigabot.infrastructure.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.infrastructure.extraction.extractor.ExtractorContext

class SemesterResultsExtractor(
    private val semesterResultsWithQueryStep: SemesterResultsWithQueryStep
) {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
        periodIdentified: String
    ): StepResponse {
        return semesterResultsWithQueryStep.execute(connection, extractorContext, periodIdentified).also {
            if (it is StepError) return it
        }
    }
}
