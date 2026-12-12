package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

interface EnrollmentGateway {

    suspend fun find(studentId: UserID, offering: SubjectOffering): Enrollment?

    suspend fun findAll(studentId: UserID, period: AcademicPeriod): List<Enrollment>

    suspend fun findPeriods(studentId: UserID): List<AcademicPeriod>

    suspend fun save(enrollment: Enrollment)
}
