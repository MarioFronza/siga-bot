package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.ValueObject
import java.time.LocalDate

data class PartialGrades(val assessments: List<Assessment>, val average: Grade?) : ValueObject {

    fun newlyGraded(previous: PartialGrades): List<Pair<Assessment, Grade>> {
        val previousGrades = previous.assessments.associate { it.identity to it.grade }
        return assessments.mapNotNull { assessment -> assessment.grade?.takeIf { it != previousGrades[assessment.identity] }?.let { assessment to it } }
    }
}

data class Assessment(
    val code: String,
    val name: String,
    val date: LocalDate?,
    val grade: Grade?,
    val classAverage: Grade?,
) : ValueObject {

    val identity: String get() = code.ifBlank { name }
}
