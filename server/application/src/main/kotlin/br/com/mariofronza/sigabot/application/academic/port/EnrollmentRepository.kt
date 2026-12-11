package br.com.mariofronza.sigabot.application.academic.port

import br.com.mariofronza.sigabot.domain.catalog.SubjectOffering
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserId

interface EnrollmentRepository {

    suspend fun find(studentId: UserId, offering: SubjectOffering): Enrollment?

    suspend fun findAll(studentId: UserId, period: AcademicPeriod): List<Enrollment>

    suspend fun findPeriods(studentId: UserId): List<AcademicPeriod>

    suspend fun save(enrollment: Enrollment)
}
