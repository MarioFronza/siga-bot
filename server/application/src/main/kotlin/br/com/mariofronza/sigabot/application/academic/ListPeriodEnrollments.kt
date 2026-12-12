package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.application.academic.port.EnrollmentRepository
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

class ListPeriodEnrollments(private val enrollments: EnrollmentRepository) {

    suspend operator fun invoke(studentId: UserID, period: AcademicPeriod): List<Enrollment> = enrollments.findAll(studentId, period)
}
