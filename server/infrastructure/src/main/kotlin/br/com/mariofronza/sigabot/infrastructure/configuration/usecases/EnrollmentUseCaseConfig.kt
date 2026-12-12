package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.DefaultListEnrollmentsUseCase
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.DefaultListEnrolledPeriodsUseCase
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway

class EnrollmentUseCaseConfig(enrollments: EnrollmentGateway) {
    val listEnrolledPeriods = DefaultListEnrolledPeriodsUseCase(enrollments)
    val listEnrollments = DefaultListEnrollmentsUseCase(enrollments)
}
