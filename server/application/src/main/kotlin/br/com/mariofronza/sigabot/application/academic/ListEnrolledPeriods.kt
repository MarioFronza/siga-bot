package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.application.academic.port.EnrollmentRepository
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

class ListEnrolledPeriods(private val enrollments: EnrollmentRepository) {

    suspend operator fun invoke(studentId: UserID): List<AcademicPeriod> = enrollments.findPeriods(studentId)
}
