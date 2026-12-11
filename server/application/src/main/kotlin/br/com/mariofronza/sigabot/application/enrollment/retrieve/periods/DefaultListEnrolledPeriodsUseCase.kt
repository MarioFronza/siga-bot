package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway

class DefaultListEnrolledPeriodsUseCase(private val enrollments: EnrollmentGateway) : ListEnrolledPeriodsUseCase() {

    override suspend fun execute(input: ListEnrolledPeriodsCommand) =
        enrollments.findPeriods(input.studentId).map(EnrolledPeriodOutput::from)
}
