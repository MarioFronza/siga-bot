package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.academic.port.EnrollmentRepository

class ListPeriodEnrollments(private val enrollments: EnrollmentRepository) {

    suspend operator fun invoke(studentId: UserId, period: AcademicPeriod): List<Enrollment> = enrollments.findAll(studentId, period)
}
