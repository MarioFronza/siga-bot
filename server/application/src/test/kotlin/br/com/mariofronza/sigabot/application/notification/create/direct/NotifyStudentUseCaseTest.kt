package br.com.mariofronza.sigabot.application.notification.create.direct

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Instant

class NotifyStudentUseCaseTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val ana = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
        .rename("Ana Souza")
    val users: UserGateway = mockk()
    val notifications: NotificationGateway = mockk()
    val outbox: PushOutboxGateway = mockk(relaxed = true)
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
    }
    val notify = DefaultNotifyStudentUseCase(users, notifications, outbox, transaction)

    beforeTest {
        clearMocks(outbox, answers = false)
        coEvery { users.findById(ana.id) } returns ana
        coEvery { notifications.create(ana.id, "Oi", NotificationKind.ANNOUNCEMENT) } returns
            Notification(NotificationID(7), ana.id, "Oi", NotificationKind.ANNOUNCEMENT, now)
    }

    test("keeps the notification and queues its push for the student") {
        notify.execute(NotifyStudentCommand(ana.id, "Oi")).success() shouldBe
            NotifyStudentOutput(NotificationID(7), "Oi", NotificationKind.ANNOUNCEMENT, now, ana.id, "Ana Souza")

        coVerify { outbox.add(ana.id, "Oi") }
    }

    test("refuses a student that does not exist") {
        val gone = UserID.generate()
        coEvery { users.findById(gone) } returns null

        notify.execute(NotifyStudentCommand(gone, "Oi")).failure() shouldBe UserNotFound(gone)
        coVerify(exactly = 0) { outbox.add(any(), any()) }
    }

    test("refuses a blank message") {
        notify.execute(NotifyStudentCommand(ana.id, " ")).failure().shouldBeInstanceOf<InvalidInput>()
    }
})
