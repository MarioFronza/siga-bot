package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto

import java.time.LocalDate

data class PartialGradesOutput(
    val assessments: List<AssessmentRow>,
    val average: Double?,
)

data class AssessmentRow(
    val code: String,
    val name: String,
    val date: LocalDate?,
    val grade: Double?,
    val classAverage: Double?,
)
