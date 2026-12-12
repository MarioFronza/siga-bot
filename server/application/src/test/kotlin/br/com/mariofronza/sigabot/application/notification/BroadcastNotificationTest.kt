package br.com.mariofronza.sigabot.application.notification

import arrow.core.nonEmptyListOf
import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.assertRaised
import br.com.mariofronza.sigabot.application.notification.port.NotificationRepository
import br.com.mariofronza.sigabot.application.notification.port.PushSender
import br.com.mariofronza.sigabot.application.succeeding
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerifyOrder
import io.mockk.mockk

class BroadcastNotificationTest : FunSpec({

    test("keeps the announcement in every active student's notifications and pushes it") {
        val notifications: NotificationRepository = mockk(relaxed = true)
        val pushSender: PushSender = mockk(relaxed = true)

        succeeding { BroadcastNotification(notifications, pushSender)("As notas saíram") }

        coVerifyOrder {
            notifications.saveForEveryActiveUser("As notas saíram", NotificationKind.ANNOUNCEMENT)
            context(any<Raise<NotificationError>>()) { pushSender.sendToAll("As notas saíram") }
        }
    }

    test("refuses a blank or too long announcement before storing anything") {
        val notifications: NotificationRepository = mockk(relaxed = true)
        val broadcast = BroadcastNotification(notifications, mockk(relaxed = true))

        assertRaised { broadcast(" ") } shouldBe InvalidInput(Notification(nonEmptyListOf(Error("message", "must not be blank"))))
        assertRaised { broadcast("x".repeat(501)) } shouldBe
            InvalidInput(Notification(nonEmptyListOf(Error("message", "size must be between 0 and 500"))))
    }
})
