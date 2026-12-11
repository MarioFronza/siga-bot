package br.com.mariofronza.sigabot.application.academic.port

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID

interface EnrollmentRepository {

    suspend fun find(studentId: UserID, offering: SubjectOffering): Enrollment?

    suspend fun findAll(studentId: UserID, period: AcademicPeriod): List<Enrollment>

    suspend fun findPeriods(studentId: UserID): List<AcademicPeriod>

    suspend fun save(enrollment: Enrollment)
}
