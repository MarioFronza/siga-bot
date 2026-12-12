package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

class ListEnrolledPeriods(private val enrollments: EnrollmentGateway) {

    suspend operator fun invoke(studentId: UserID): List<AcademicPeriod> = enrollments.findPeriods(studentId)
}
