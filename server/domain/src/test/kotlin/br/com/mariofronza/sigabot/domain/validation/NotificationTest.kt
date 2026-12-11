package br.com.mariofronza.sigabot.domain.validation

import arrow.core.nonEmptyListOf
import arrow.core.raise.RaiseAccumulate
import arrow.core.raise.context.raise
import br.com.mariofronza.sigabot.domain.assertRaised
import br.com.mariofronza.sigabot.domain.succeeding
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import br.com.mariofronza.sigabot.domain.validation.handler.ThrowsValidationHandler
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class NotificationTest : FunSpec({

    fun failing(vararg errors: Error) = object : Validator() {
        context(accumulated: RaiseAccumulate<Error>)
        override fun validate() {
            errors.forEach { error -> accumulated.accumulating { raise(error) } }
        }
    }

    test("collects every error of every validator in order") {
        val notification = assertRaised<Notification> {
            Notification.validate(failing(Error("email", "bad")), failing(Error("cpf", "bad"), Error("password", "bad")))
        }

        notification shouldBe Notification(nonEmptyListOf(Error("email", "bad"), Error("cpf", "bad"), Error("password", "bad")))
    }

    test("passes when no validator finds an error") {
        succeeding<Notification, Unit> { Notification.validate(failing(), failing()) }
    }

    test("throws the first error when validating fail-fast") {
        shouldThrow<IllegalArgumentException> { ThrowsValidationHandler.validate(failing(Error("year", "first"), Error("term", "second"))) }
            .message shouldBe "first"
    }
})
