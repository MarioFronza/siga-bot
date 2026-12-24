package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment

data class EnrollmentListOutput(
    val subject: String,
    val classSection: String,
    val courseLoad: Int,
    val finalGrade: Double?,
    val absences: Int,
    val attendancePercentage: Double?,
    val result: String,
    val partialAverage: Double? = null,
    val assessments: List<AssessmentOutput> = emptyList(),
) {

    companion object {
        fun from(enrollment: Enrollment) = EnrollmentListOutput(
            subject = enrollment.offering.subject,
            classSection = enrollment.offering.classSection,
            courseLoad = enrollment.offering.courseLoad,
            finalGrade = enrollment.grade?.value,
            absences = enrollment.absences,
            attendancePercentage = enrollment.attendance?.percentage,
            result = enrollment.result,
            partialAverage = enrollment.partialGrades?.average?.value,
            assessments = enrollment.partialGrades?.assessments.orEmpty().map {
                AssessmentOutput(it.code, it.name, it.date, it.grade?.value, it.classAverage?.value)
            },
        )
    }
}
