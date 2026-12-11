package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.ValueObject

data class SemesterOutcome(
    val grade: Grade?,
    val absences: Int,
    val attendance: Attendance?,
    val result: String,
) : ValueObject
