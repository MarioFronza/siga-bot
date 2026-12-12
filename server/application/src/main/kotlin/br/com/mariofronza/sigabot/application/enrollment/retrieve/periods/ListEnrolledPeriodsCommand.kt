package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.domain.user.UserID

data class ListEnrolledPeriodsCommand(val studentId: UserID)
