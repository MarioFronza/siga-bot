package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.Identifier
import br.com.mariofronza.sigabot.domain.user.UserID

data class EnrollmentID(val studentId: UserID, val offering: SubjectOffering.Key) : Identifier
