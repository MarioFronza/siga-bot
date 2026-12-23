package br.com.mariofronza.sigabot.application.sync.student

import arrow.core.raise.Raise
import arrow.core.raise.either
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.AssessmentGraded
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentID
import br.com.mariofronza.sigabot.domain.enrollment.GradePosted
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import org.slf4j.LoggerFactory
import java.util.Locale

class DefaultSyncStudentUseCase(
    private val users: UserGateway,
    private val enrollments: EnrollmentGateway,
    private val academicSystems: List<AcademicSystemGateway>,
    private val credentialCipher: CredentialCipher,
    private val outbox: PushOutboxGateway,
    private val notifications: NotificationGateway,
    private val transaction: TransactionRunner,
) : SyncStudentUseCase() {

    override suspend fun execute(input: SyncStudentCommand) = either {
        SyncStudentOutput(input.student.academicAccounts.flatMap { sync(input.student, it, input.scope) }.distinct())
    }

    context(_: Raise<AcademicSystemError>)
    private suspend fun sync(user: User, account: AcademicAccount, scope: SyncScope): List<AcademicPeriod> {
        logger.debug("Syncing user {} at {}", user.id, account.institution)
        val record = systemFor(account).fetch(credentialsOf(account), scope)
        val student = user.rename(record.studentName)

        transaction.inTransaction {
            store(user, student, record).forEach { enrollment ->
                enrollment.publishDomainEvents { event ->
                    when (event) {
                        is GradePosted -> announce(student, event)
                        is AssessmentGraded -> announce(student, event)
                    }
                }
            }
        }
        return record.periods
    }

    private suspend fun store(stored: User, student: User, record: AcademicRecord): List<Enrollment> {
        if (student.fullName != stored.fullName) users.save(student)
        val existing = record.results.map { it.offering.period }.distinct()
            .flatMap { enrollments.findAll(student.id, it) }
            .associateBy { it.id }
        return record.results.map { result ->
            val previous = existing[EnrollmentID(student.id, result.offering.key)]
            Enrollment.record(student.id, result.offering, previous, result.outcome, result.partialGrades)
                .also { if (it.differsFrom(previous)) enrollments.save(it) }
        }
    }

    private suspend fun announce(student: User, event: GradePosted) {
        logger.info("New grade for user {} in {}", student.id, event.offering.subject)
        val message = "${student.username}, você possui uma nota nova da matéria ${event.offering.subject}"
        outbox.add(student.id, message)
        notifications.create(student.id, message, NotificationKind.GRADE_POSTED, event.offering.period)
    }

    private suspend fun announce(student: User, event: AssessmentGraded) {
        logger.info("New assessment grade for user {} in {}", student.id, event.offering.subject)
        val message = "Saiu sua nota em ${event.assessment} de ${event.offering.subject}: ${"%.1f".format(BRAZIL, event.grade.value)}"
        outbox.add(student.id, message)
        notifications.create(student.id, message, NotificationKind.GRADE_POSTED, event.offering.period)
    }

    private fun systemFor(account: AcademicAccount) =
        checkNotNull(academicSystems.firstOrNull { it.institution == account.institution }) {
            "No academic system for ${account.institution}"
        }

    private fun credentialsOf(account: AcademicAccount) = AcademicSystemGateway.Credentials(
        login = credentialCipher.decrypt(account.loginCiphertext),
        password = credentialCipher.decrypt(account.passwordCiphertext),
    )

    companion object {
        private val logger = LoggerFactory.getLogger(DefaultSyncStudentUseCase::class.java)
        private val BRAZIL = Locale.of("pt", "BR")
    }
}
