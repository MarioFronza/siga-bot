package br.com.mariofronza.sigabot.application.academic

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.error.AcademicSystemError
import br.com.mariofronza.sigabot.domain.enrollment.GradePosted
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.application.academic.port.AcademicRecord
import br.com.mariofronza.sigabot.application.academic.port.AcademicSystem
import br.com.mariofronza.sigabot.application.academic.port.EnrollmentRepository
import br.com.mariofronza.sigabot.application.academic.port.SyncScope
import br.com.mariofronza.sigabot.application.identity.port.SecretCipher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.application.notification.port.Outbox
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import org.slf4j.LoggerFactory

class SyncStudentGrades(
    private val users: UserRepository,
    private val enrollments: EnrollmentRepository,
    private val academicSystems: List<AcademicSystem>,
    private val secretCipher: SecretCipher,
    private val outbox: Outbox,
    private val notifications: NotificationRepository,
    private val transaction: TransactionRunner,
) {

    context(_: Raise<AcademicSystemError>)
    suspend operator fun invoke(user: User, scope: SyncScope): List<AcademicPeriod> =
        user.academicAccounts.flatMap { sync(user, it, scope) }.distinct()

    context(_: Raise<AcademicSystemError>)
    private suspend fun sync(user: User, account: AcademicAccount, scope: SyncScope): List<AcademicPeriod> {
        logger.debug("Syncing user {} at {}", user.id, account.institution)
        val record = systemFor(account).fetch(credentialsOf(account), scope)
        val student = user.rename(record.studentName)

        transaction.inTransaction { store(user, student, record).forEach { announce(student, it) } }
        return record.periods
    }

    private suspend fun store(stored: User, student: User, record: AcademicRecord): List<GradePosted> {
        if (student != stored) users.save(student)
        val existing = record.results.map { it.offering.period }.distinct()
            .flatMap { enrollments.findAll(student.id, it) }
            .associateBy { it.offering.key }
        return record.results.flatMap { result ->
            val previous = existing[result.offering.key]
            val recorded = Enrollment.record(student.id, result.offering, previous, result.outcome)
            if (recorded.enrollment != previous) enrollments.save(recorded.enrollment)
            recorded.events
        }
    }

    private suspend fun announce(student: User, event: GradePosted) {
        logger.info("New grade for user {} in {}", student.id, event.offering.subject)
        val message = "${student.username}, você possui uma nota nova da matéria ${event.offering.subject}"
        outbox.add(student.id, message)
        notifications.save(Notification(recipient = student.id, message = message, kind = NotificationKind.GRADE_POSTED))
    }

    private fun systemFor(account: AcademicAccount) =
        checkNotNull(academicSystems.firstOrNull { it.institution == account.institution }) {
            "No academic system for ${account.institution}"
        }

    private fun credentialsOf(account: AcademicAccount) = AcademicSystem.Credentials(
        login = secretCipher.decrypt(account.loginCiphertext),
        password = secretCipher.decrypt(account.passwordCiphertext),
    )

    companion object {
        private val logger = LoggerFactory.getLogger(SyncStudentGrades::class.java)
    }
}
