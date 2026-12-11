package br.com.mariofronza.sigabot.application.academic

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.error.AcademicSystemError
import br.com.mariofronza.sigabot.application.succeeding
import br.com.mariofronza.sigabot.domain.catalog.SubjectOffering
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import io.mockk.coVerify

class SyncStudentGradesTest : FunSpec({

    val users: UserRepository = mockk(relaxed = true)
    val enrollments: EnrollmentRepository = mockk(relaxed = true)
    val siga: AcademicSystem = mockk()
    val outbox: Outbox = mockk(relaxed = true)
    val notifications: NotificationRepository = mockk(relaxed = true)
    val cipher: SecretCipher = mockk()
    var insideTransaction = false
    var committed = false
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T {
            insideTransaction = true
            return block().also { insideTransaction = false; committed = true }
        }
    }
    val sync = SyncStudentGrades(users, enrollments, listOf(siga), cipher, outbox, notifications, transaction)

    val period = AcademicPeriod(2026, 1)
    val user = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "login", byteArrayOf(1), "password"))
    val offering = SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", "Banco de Dados", 72)

    fun outcome(grade: Double) = SemesterOutcome(Grade(grade), 0, Attendance(100.0), "Aprovado")
    fun stored(grade: Double) = Enrollment(user.id, offering, Grade(grade), 0, Attendance(100.0), "Aprovado")
    fun sigaReports(grade: Double) {
        coEvery { context(any<Raise<AcademicSystemError>>()) { siga.fetch(AcademicSystem.Credentials("plain-login", "plain-password"), SyncScope.Period(period)) } } returns
            AcademicRecord("Ana Souza", listOf(period), listOf(AcademicRecord.Result(offering, outcome(grade))))
    }

    beforeTest {
        clearMocks(users, enrollments, outbox, notifications, answers = false)
        committed = false
        coEvery { siga.institution } returns InstitutionCode.UDESC
        coEvery { cipher.decrypt("login") } returns "plain-login"
        coEvery { cipher.decrypt("password") } returns "plain-password"
    }

    test("stores what SIGA reports in one transaction and answers the synced periods") {
        sigaReports(8.0)
        coEvery { enrollments.findAll(user.id, period) } returns emptyList()
        val saved = slot<Enrollment>()
        coEvery { enrollments.save(capture(saved)) } returns Unit

        succeeding { sync(user, SyncScope.Period(period)) } shouldBe listOf(period)

        saved.captured shouldBe stored(8.0)
        coVerify { users.save(user.rename("Ana Souza")) }
        committed shouldBe true
    }

    test("queues a push in the same transaction when a stored grade changes") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))
        var queuedInsideTransaction = false
        coEvery { outbox.add(any(), any()) } answers { queuedInsideTransaction = insideTransaction }

        succeeding { sync(user, SyncScope.Period(period)) }

        coVerify { outbox.add(user.id, "Ana, você possui uma nota nova da matéria Banco de Dados") }
        queuedInsideTransaction shouldBe true
    }

    test("keeps the new grade in the student's notifications") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))

        succeeding { sync(user, SyncScope.Period(period)) }

        coVerify { notifications.save(Notification(recipient = user.id, message = "Ana, você possui uma nota nova da matéria Banco de Dados", kind = NotificationKind.GRADE_POSTED)) }
    }

    test("writes nothing when SIGA reports what is already stored") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5))

        succeeding { sync(user.rename("Ana Souza"), SyncScope.Period(period)) }

        coVerify(exactly = 0) { users.save(any()) }
        coVerify(exactly = 0) { enrollments.save(any()) }
    }

    test("stays quiet when the grade did not change") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5))

        succeeding { sync(user, SyncScope.Period(period)) }

        coVerify(exactly = 0) { outbox.add(any(), any()) }
    }

    test("queues nothing when storing fails") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))
        coEvery { enrollments.save(any()) } throws IllegalStateException("database down")

        shouldThrow<IllegalStateException> { succeeding { sync(user, SyncScope.Period(period)) } }

        coVerify(exactly = 0) { outbox.add(any(), any()) }
        coVerify(exactly = 0) { notifications.save(any()) }
    }
})
