package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

class ListPeriodEnrollments(private val enrollments: EnrollmentGateway) {

    suspend operator fun invoke(studentId: UserID, period: AcademicPeriod): List<Enrollment> = enrollments.findAll(studentId, period)
}
