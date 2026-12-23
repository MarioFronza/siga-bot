package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.events.DomainEvent
import br.com.mariofronza.sigabot.domain.user.UserID

data class AssessmentGraded(
    val studentId: UserID,
    val offering: SubjectOffering,
    val assessment: String,
    val grade: Grade,
) : DomainEvent
