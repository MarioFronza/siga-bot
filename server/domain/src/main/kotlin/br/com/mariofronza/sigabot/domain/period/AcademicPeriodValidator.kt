package br.com.mariofronza.sigabot.domain.period

import arrow.core.raise.RaiseAccumulate
import arrow.core.raise.context.ensure
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator

class AcademicPeriodValidator(private val year: Int, private val term: Int) : Validator() {

    context(errors: RaiseAccumulate<Error>)
    override fun validate() {
        errors.accumulating { ensure(year > 1900) { Error("year", "Year $year is not a valid academic year") } }
        errors.accumulating { ensure(term > 0) { Error("term", "Term $term is not a valid academic term") } }
    }
}
