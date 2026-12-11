package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.academic.port.EnrollmentRepository

class ListEnrolledPeriods(private val enrollments: EnrollmentRepository) {

    suspend operator fun invoke(studentId: UserId): List<AcademicPeriod> = enrollments.findPeriods(studentId)
}
