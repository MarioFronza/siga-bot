package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.ValueObject
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod

data class SubjectOffering(
    val institution: InstitutionCode,
    val period: AcademicPeriod,
    val course: String,
    val classSection: String,
    val subject: String,
    val courseLoad: Int,
) : ValueObject {

    init {
        require(course.isNotBlank() && classSection.isNotBlank() && subject.isNotBlank()) {
            "An offering needs a course, a class section and a subject"
        }
        require(courseLoad >= 0) { "Course load $courseLoad cannot be negative" }
    }

    val key: Key get() = Key(institution, period, course, classSection, subject)

    data class Key(
        val institution: InstitutionCode,
        val period: AcademicPeriod,
        val course: String,
        val classSection: String,
        val subject: String,
    )
}
