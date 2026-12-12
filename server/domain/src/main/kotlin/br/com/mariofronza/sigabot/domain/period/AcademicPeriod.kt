package br.com.mariofronza.sigabot.domain.period

import br.com.mariofronza.sigabot.domain.ValueObject
import br.com.mariofronza.sigabot.domain.validation.handler.ThrowsValidationHandler

data class AcademicPeriod(val year: Int, val term: Int) : ValueObject, Comparable<AcademicPeriod> {

    init {
        ThrowsValidationHandler.validate(AcademicPeriodValidator(year, term))
    }

    override fun compareTo(other: AcademicPeriod) = compareValuesBy(this, other, AcademicPeriod::year, AcademicPeriod::term)

    override fun toString() = "$year/$term"

    companion object {
        fun parse(text: String): AcademicPeriod {
            val parts = text.trim().split("/")
            require(parts.size == 2) { "Period '$text' is not in the year/term format" }
            val (year, term) = parts.map { requireNotNull(it.toIntOrNull()) { "Period '$text' is not in the year/term format" } }
            return AcademicPeriod(year, term)
        }
    }
}
