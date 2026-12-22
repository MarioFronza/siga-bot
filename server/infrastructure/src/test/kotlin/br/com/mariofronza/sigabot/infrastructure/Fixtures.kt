package br.com.mariofronza.sigabot.infrastructure

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.user.create.CreateUserCommand
import br.com.mariofronza.sigabot.application.user.create.DefaultCreateUserUseCase
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.enrollment.EnrollmentPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.institution.InstitutionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.NotificationPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.PushOutboxPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.services.crypto.AesCredentialCipher
import br.com.mariofronza.sigabot.infrastructure.services.crypto.BCryptPasswordHasher
import br.com.mariofronza.sigabot.infrastructure.session.JwtAccessTokenGateway
import br.com.mariofronza.sigabot.infrastructure.session.SessionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.sync.SyncJobPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

object Fixtures {
    val now: Instant = Instant.parse("2026-11-20T12:00:00Z")
    val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)
    val period = AcademicPeriod(2026, 1)

    val transaction by lazy { JooqTransactionRunner(TestDatabase.dsl) }
    val users by lazy { UserPostgresGateway(TestDatabase.dsl) }
    val institutions by lazy { InstitutionPostgresGateway(TestDatabase.dsl) }
    val sessions by lazy { SessionPostgresGateway(TestDatabase.dsl) }
    val enrollments by lazy { EnrollmentPostgresGateway(TestDatabase.dsl) }
    val notifications by lazy { NotificationPostgresGateway(TestDatabase.dsl) }
    val outbox by lazy { PushOutboxPostgresGateway(TestDatabase.dsl) }
    val syncJobs by lazy { SyncJobPostgresGateway(TestDatabase.dsl) }
    val cipher = AesCredentialCipher("0123456789abcdef0123456789abcdef")
    val hasher = BCryptPasswordHasher()
    val accessTokens = JwtAccessTokenGateway(JWTUtil("test-secret-test-secret-test-secret-0123"))

    private val createUser by lazy { DefaultCreateUserUseCase(users, institutions, hasher, cipher, syncJobs, transaction, clock) }

    suspend fun signUp(email: String, cpf: String = cpfFor(email), password: String = "secret"): UserID =
        createUser.execute(CreateUserCommand(email, password, cpf, "siga")).fold({ throw AssertionError("Unexpected $it") }, { it.id })

    fun offering(subject: String, period: AcademicPeriod = Fixtures.period) =
        SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", subject, 72)

    fun outcome(grade: Double?) = SemesterOutcome(grade?.let(::Grade), 2, Attendance(95.0), "Aprovado")

    private fun cpfFor(email: String) = (email.hashCode().toLong() and 0xFFFFFFFFL).toString().padStart(11, '0')
}

class FakeSiga(var studentName: String = "Ana Souza", var results: List<AcademicRecord.Result> = emptyList()) : AcademicSystemGateway {

    override val institution = InstitutionCode.UDESC

    context(_: Raise<AcademicSystemError>)
    override suspend fun fetch(credentials: AcademicSystemGateway.Credentials, scope: SyncScope) =
        AcademicRecord(studentName, results.map { it.offering.period }.distinct(), results)
}

class FakePush : PushGateway {

    val broadcasts = mutableListOf<String>()
    val direct = mutableListOf<Pair<UserID, String>>()

    context(_: Raise<NotificationError>)
    override suspend fun sendToAll(message: String) {
        broadcasts += message
    }

    context(_: Raise<NotificationError>)
    override suspend fun sendTo(recipient: UserID, message: String) {
        direct += recipient to message
    }
}

class FakeMailer : PasswordResetMailer {

    val sent = mutableListOf<Pair<Email, String>>()

    override suspend fun send(to: Email, token: String) {
        sent += to to token
    }

    fun tokenFor(email: String) = sent.last { it.first.value == email }.second
}
