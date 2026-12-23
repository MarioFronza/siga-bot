package br.com.mariofronza.sigabot.application.sync.student

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.enrollment.SemesterOutcome
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDate

class SyncStudentUseCaseTest : FunSpec({

    val users: UserGateway = mockk(relaxed = true)
    val enrollments: EnrollmentGateway = mockk(relaxed = true)
    val siga: AcademicSystemGateway = mockk()
    val outbox: PushOutboxGateway = mockk(relaxed = true)
    val notifications: NotificationGateway = mockk(relaxed = true)
    val cipher: CredentialCipher = mockk()
    var insideTransaction = false
    var committed = false
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T {
            insideTransaction = true
            return block().also { insideTransaction = false; committed = true }
        }
    }
    val syncStudent = DefaultSyncStudentUseCase(users, enrollments, listOf(siga), cipher, outbox, notifications, transaction)

    val period = AcademicPeriod(2026, 1)
    val user = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "login", byteArrayOf(1), "password"))
    val offering = SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", "Banco de Dados", 72)

    fun outcome(grade: Double) = SemesterOutcome(Grade(grade), 0, Attendance(100.0), "Aprovado")
    fun stored(grade: Double) = Enrollment(user.id, offering, Grade(grade), 0, Attendance(100.0), "Aprovado")
    fun sigaReports(grade: Double) {
        coEvery { context(any<Raise<AcademicSystemError>>()) { siga.fetch(AcademicSystemGateway.Credentials("plain-login", "plain-password"), SyncScope.Period(period)) } } returns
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

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success() shouldBe SyncStudentOutput(listOf(period))

        saved.captured shouldBe stored(8.0)
        coVerify { users.save(user.rename("Ana Souza")) }
        committed shouldBe true
    }

    test("queues a push in the same transaction when a stored grade changes") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))
        var queuedInsideTransaction = false
        coEvery { outbox.add(any(), any()) } answers { queuedInsideTransaction = insideTransaction }

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success()

        coVerify { outbox.add(user.id, "Ana, você possui uma nota nova da matéria Banco de Dados") }
        queuedInsideTransaction shouldBe true
    }

    test("keeps the new grade in the student's notifications") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success()

        coVerify { notifications.create(user.id, "Ana, você possui uma nota nova da matéria Banco de Dados", NotificationKind.GRADE_POSTED, period) }
    }

    test("writes nothing when SIGA reports what is already stored") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5))

        syncStudent.execute(SyncStudentCommand(user.rename("Ana Souza"), SyncScope.Period(period))).success()

        coVerify(exactly = 0) { users.save(any()) }
        coVerify(exactly = 0) { enrollments.save(any()) }
    }

    test("stays quiet when the grade did not change") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5))

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success()

        coVerify(exactly = 0) { outbox.add(any(), any()) }
    }

    test("queues a push with the grade of an assessment that got one") {
        fun partial(grade: Double?) = PartialGrades(listOf(Assessment("T2", "Trabalho 2", LocalDate.of(2026, 4, 14), grade?.let(::Grade), Grade(6.9))), null)
        coEvery { context(any<Raise<AcademicSystemError>>()) { siga.fetch(any(), any()) } } returns
            AcademicRecord("Ana Souza", listOf(period), listOf(AcademicRecord.Result(offering, outcome(9.5), partial(8.0))))
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5).copy(partialGrades = partial(null)))

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success()

        coVerify { outbox.add(user.id, "Saiu sua nota em Trabalho 2 de Banco de Dados: 8,0") }
        coVerify { notifications.create(user.id, "Saiu sua nota em Trabalho 2 de Banco de Dados: 8,0", NotificationKind.GRADE_POSTED, period) }
    }

    test("writes the assessment grade with one decimal and a comma") {
        fun partial(grade: Double?) = PartialGrades(listOf(Assessment("P1", "Prova 1", null, grade?.let(::Grade), null)), null)
        coEvery { context(any<Raise<AcademicSystemError>>()) { siga.fetch(any(), any()) } } returns
            AcademicRecord("Ana Souza", listOf(period), listOf(AcademicRecord.Result(offering, outcome(9.5), partial(25.0 / 3))))
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(9.5).copy(partialGrades = partial(null)))

        syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success()

        coVerify { outbox.add(user.id, "Saiu sua nota em Prova 1 de Banco de Dados: 8,3") }
    }

    test("queues nothing when storing fails") {
        sigaReports(9.5)
        coEvery { enrollments.findAll(user.id, period) } returns listOf(stored(0.0))
        coEvery { enrollments.save(any()) } throws IllegalStateException("database down")

        shouldThrow<IllegalStateException> { syncStudent.execute(SyncStudentCommand(user, SyncScope.Period(period))).success() }

        coVerify(exactly = 0) { outbox.add(any(), any()) }
        coVerify(exactly = 0) { notifications.create(any(), any(), any()) }
    }
})
