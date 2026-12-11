package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod

class DefaultListEnrollmentsUseCase(private val enrollments: EnrollmentGateway) : ListEnrollmentsUseCase() {

    override suspend fun execute(input: ListEnrollmentsCommand) =
        enrollments.findAll(input.studentId, AcademicPeriod(input.year, input.term)).map(EnrollmentListOutput::from)
}
