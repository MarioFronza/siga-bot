package br.com.mariofronza.sigabot.application.academic.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope

interface AcademicSystem {

    val institution: InstitutionCode

    context(_: Raise<AcademicSystemError>)
    suspend fun fetch(credentials: Credentials, scope: SyncScope): AcademicRecord

    data class Credentials(val login: String, val password: String)
}

data class AcademicRecord(
    val studentName: String,
    val periods: List<AcademicPeriod>,
    val results: List<Result>,
) {
    data class Result(val offering: SubjectOffering, val outcome: SemesterOutcome)
}
