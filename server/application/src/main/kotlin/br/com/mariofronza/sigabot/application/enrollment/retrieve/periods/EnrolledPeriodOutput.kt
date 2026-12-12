package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod

data class EnrolledPeriodOutput(val year: Int, val term: Int) {

    companion object {
        fun from(period: AcademicPeriod) = EnrolledPeriodOutput(period.year, period.term)
    }
}
