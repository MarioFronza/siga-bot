package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.application.UseCase

abstract class ListEnrollmentsUseCase : UseCase<ListEnrollmentsCommand, List<EnrollmentListOutput>>()
