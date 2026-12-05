package br.com.mariofronza.sigabot.extraction.extractor.periods

import br.com.mariofronza.sigabot.extraction.apisteps.StepResponse
import br.com.mariofronza.sigabot.extraction.apisteps.semesterresults.SemesterResultsStep
import br.com.mariofronza.sigabot.extraction.connector.SigaConnector
import br.com.mariofronza.sigabot.extraction.extractor.ExtractorContext

class PeriodsExtractor(
    private val semesterResultsStep: SemesterResultsStep,
) {

    suspend fun execute(
        connection: SigaConnector,
        extractorContext: ExtractorContext,
    ): StepResponse {
        return semesterResultsStep.execute(connection, extractorContext).also {
            if (it is StepResponse.StepError) return it
        }
    }
}
