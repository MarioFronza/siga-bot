package br.com.mariofronza.sigabot.infrastructure.enrollment.presenters

import br.com.mariofronza.sigabot.api.Assessment
import br.com.mariofronza.sigabot.api.Enrollment as EnrollmentResponse
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.EnrollmentListOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.EnrolledPeriodOutput

fun EnrolledPeriodOutput.toApi() = Term(year, term)

fun EnrollmentListOutput.toApi() = EnrollmentResponse(
    subject = subject,
    classSection = classSection,
    courseLoad = courseLoad,
    finalGrade = finalGrade,
    absences = absences,
    attendancePercentage = attendancePercentage,
    result = result,
    partialAverage = partialAverage,
    assessments = assessments.map { Assessment(it.code, it.name, it.date?.toString(), it.grade, it.classAverage) },
)
