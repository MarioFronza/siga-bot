package br.com.mariofronza.sigabot.infrastructure.enrollment

import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jooq.JSONB
import java.time.LocalDate

@Serializable
private data class PartialGradesJson(val average: Double?, val assessments: List<AssessmentJson>)

@Serializable
private data class AssessmentJson(val code: String, val name: String, val date: String?, val grade: Double?, val classAverage: Double?)

internal fun PartialGrades.toJsonb(): JSONB = JSONB.valueOf(
    Json.encodeToString(
        PartialGradesJson(
            average?.value,
            assessments.map { AssessmentJson(it.code, it.name, it.date?.toString(), it.grade?.value, it.classAverage?.value) },
        )
    )
)

internal fun JSONB.toPartialGrades(): PartialGrades = Json.decodeFromString<PartialGradesJson>(data()).let { json ->
    PartialGrades(
        json.assessments.map { Assessment(it.code, it.name, it.date?.let(LocalDate::parse), it.grade?.let(::Grade), it.classAverage?.let(::Grade)) },
        json.average?.let(::Grade),
    )
}
