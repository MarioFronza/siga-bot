package br.com.mariofronza.sigabot.usecases.academic.port

import br.com.mariofronza.sigabot.entity.catalog.SubjectOffering
import br.com.mariofronza.sigabot.entity.enrollment.Enrollment
import br.com.mariofronza.sigabot.entity.term.AcademicPeriod
import br.com.mariofronza.sigabot.entity.user.UserId

interface EnrollmentRepository {

    suspend fun find(studentId: UserId, offering: SubjectOffering): Enrollment?

    suspend fun findAll(studentId: UserId, period: AcademicPeriod): List<Enrollment>

    suspend fun findPeriods(studentId: UserId): List<AcademicPeriod>

    suspend fun save(enrollment: Enrollment)
}
