package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import java.time.LocalDate

data class AssessmentOutput(
    val code: String,
    val name: String,
    val date: LocalDate?,
    val grade: Double?,
    val classAverage: Double?,
)
