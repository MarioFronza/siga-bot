package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.catalog.SubjectOffering
import br.com.mariofronza.sigabot.domain.user.UserId

data class GradePosted(
    val studentId: UserId,
    val offering: SubjectOffering,
    val grade: Grade,
)
