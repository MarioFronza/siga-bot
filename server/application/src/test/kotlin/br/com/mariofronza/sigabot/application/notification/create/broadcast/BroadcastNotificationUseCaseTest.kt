package br.com.mariofronza.sigabot.application.notification.create.broadcast

import arrow.core.nonEmptyListOf
import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk

class BroadcastNotificationUseCaseTest : FunSpec({

    test("keeps the announcement in every active student's notifications and pushes it") {
        val notifications: NotificationGateway = mockk(relaxed = true)
        val pushSender: PushGateway = mockk(relaxed = true)

        DefaultBroadcastNotificationUseCase(notifications, pushSender).execute(BroadcastNotificationCommand("As notas saíram")).success()

        coVerifyOrder {
            notifications.saveForEveryActiveUser("As notas saíram", NotificationKind.ANNOUNCEMENT)
            context(any<Raise<NotificationError>>()) { pushSender.sendToAll("As notas saíram") }
        }
    }

    test("refuses a blank or too long announcement before storing anything") {
        val notifications: NotificationGateway = mockk(relaxed = true)
        val broadcast = DefaultBroadcastNotificationUseCase(notifications, mockk(relaxed = true))

        broadcast.execute(BroadcastNotificationCommand(" ")).failure() shouldBe InvalidInput(Notification(nonEmptyListOf(Error("message", "must not be blank"))))
        broadcast.execute(BroadcastNotificationCommand("x".repeat(501))).failure() shouldBe
            InvalidInput(Notification(nonEmptyListOf(Error("message", "size must be between 0 and 500"))))
        coVerify(exactly = 0) { notifications.saveForEveryActiveUser(any(), any()) }
    }
})
