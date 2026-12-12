package br.com.mariofronza.sigabot.infrastructure.persistence

import arrow.core.raise.Raise
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.application.sync.student.DefaultSyncStudentUseCase
import br.com.mariofronza.sigabot.application.sync.student.SyncStudentCommand
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.enrollment.EnrollmentPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.NotificationPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.PushOutboxPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import org.jooq.ExecuteContext
import org.jooq.ExecuteListener

private inline fun <A> orFail(block: Raise<AcademicSystemError>.() -> A): A = recover(block) { throw AssertionError("Unexpected $it") }

@Tags("IntegrationTest")
class SyncCostTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val enrollments = EnrollmentPostgresGateway(TestDatabase.dsl)
    private val outbox = PushOutboxPostgresGateway(TestDatabase.dsl)
    private val notifications = NotificationPostgresGateway(TestDatabase.dsl)
    private val transaction = JooqTransactionRunner(TestDatabase.dsl)
    private val dsl = TestDatabase.dsl

    private val period = AcademicPeriod(2026, 1)
    private val siga = object : AcademicSystemGateway {
        override val institution = InstitutionCode.UDESC
        var grade = 8.0
        context(_: Raise<AcademicSystemError>)
        override suspend fun fetch(credentials: AcademicSystemGateway.Credentials, scope: SyncScope) = AcademicRecord(
            studentName = "Ana Souza",
            periods = listOf(period),
            results = (1..6).map {
                AcademicRecord.Result(
                    SubjectOffering(InstitutionCode.UDESC, period, "ESO", "ESO-1", "Disciplina $it", 72),
                    SemesterOutcome(Grade(if (it == 1) grade else 8.0), 0, Attendance(100.0), "Aprovado"),
                )
            },
        )
    }
    private val cipher = object : CredentialCipher {
        override fun encrypt(plainText: String) = plainText
        override fun decrypt(cipherText: String) = cipherText
        override fun digest(value: String) = value.toByteArray()
    }

    private suspend fun rowWrites(): Long = jdbc {
        dsl.fetchValue("select coalesce(sum(n_tup_upd + n_tup_ins + n_tup_del), 0) from pg_stat_xact_user_tables").toString().toLong()
    }

    init {
        extension(RollbackEachTest)

        test("an unchanged sync writes nothing and costs a handful of statements") {
            val sync = DefaultSyncStudentUseCase(users, enrollments, listOf(siga), cipher, outbox, notifications, transaction)
            val student = users.save(User.registerStudent(Email.of("ana@test.com"), "h", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p")))
            orFail { sync.execute(SyncStudentCommand(student, SyncScope.Period(period))).bind() }
            val stored = users.findById(student.id) ?: error("student was saved")

            var statements = 0
            dsl.configuration().set(object : ExecuteListener {
                override fun executeStart(ctx: ExecuteContext) { statements++ }
            })
            val writesBefore = rowWrites()
            orFail { sync.execute(SyncStudentCommand(stored, SyncScope.Period(period))).bind() }
            val writes = rowWrites() - writesBefore
            dsl.configuration().set(*emptyArray<ExecuteListener>())

            writes shouldBe 0
            statements shouldBeLessThanOrEqual 3
        }

        test("a changed grade writes only that enrollment, its push and its notification") {
            val sync = DefaultSyncStudentUseCase(users, enrollments, listOf(siga), cipher, outbox, notifications, transaction)
            val student = users.save(User.registerStudent(Email.of("bia@test.com"), "h", AcademicAccount(InstitutionCode.UDESC, "l2", byteArrayOf(2), "p")))
            orFail { sync.execute(SyncStudentCommand(student, SyncScope.Period(period))).bind() }
            val stored = users.findById(student.id) ?: error("student was saved")
            siga.grade = 9.5

            val writesBefore = rowWrites()
            orFail { sync.execute(SyncStudentCommand(stored, SyncScope.Period(period))).bind() }

            (rowWrites() - writesBefore) shouldBe 3
            outbox.countPending(maxAttempts = 10) shouldBe 1
        }
    }
}
