package br.com.mariofronza.sigabot.domain.notification

import arrow.core.nonEmptyListOf
import br.com.mariofronza.sigabot.domain.assertRaised
import br.com.mariofronza.sigabot.domain.succeeding
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class NotificationValidatorTest : FunSpec({

    test("accepts a message of up to 500 characters") {
        succeeding<Notification, Unit> { Notification.validate(NotificationValidator("x".repeat(500))) }
    }

    test("rejects a blank message") {
        assertRaised<Notification> { Notification.validate(NotificationValidator(" ")) } shouldBe Notification(nonEmptyListOf(Error("message", "must not be blank")))
    }

    test("rejects a message longer than 500 characters") {
        assertRaised<Notification> { Notification.validate(NotificationValidator("x".repeat(501))) } shouldBe
            Notification(nonEmptyListOf(Error("message", "size must be between 0 and 500")))
    }
})
