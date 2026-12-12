package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.user.UserID

data class ListEnrollmentsCommand(val studentId: UserID, val year: Int, val term: Int)
