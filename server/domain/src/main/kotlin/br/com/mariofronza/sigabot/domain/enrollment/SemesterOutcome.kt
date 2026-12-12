package br.com.mariofronza.sigabot.domain.enrollment

data class SemesterOutcome(
    val grade: Grade?,
    val absences: Int,
    val attendance: Attendance?,
    val result: String,
)
