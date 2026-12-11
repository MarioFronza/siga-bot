package br.com.mariofronza.sigabot.application.sync.student

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod

data class SyncStudentOutput(val periods: List<AcademicPeriod>)
