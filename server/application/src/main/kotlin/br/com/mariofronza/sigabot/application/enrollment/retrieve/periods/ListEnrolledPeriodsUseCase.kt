package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.application.UseCase

abstract class ListEnrolledPeriodsUseCase : UseCase<ListEnrolledPeriodsCommand, List<EnrolledPeriodOutput>>()
