package br.com.mariofronza.sigabot.application.notification.deliver

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.exceptions.PushFailed
import br.com.mariofronza.sigabot.domain.notification.OutboxMessage
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.MockKMatcherScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private fun MockKMatcherScope.anyRaise(): Raise<NotificationError> = any()

class DeliverOutboxUseCaseTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")

    test("delivers claimed pushes and backs off the ones that fail") {
        val outbox: PushOutboxGateway = mockk(relaxed = true)
        val pushSender: PushGateway = mockk()
        val ana = UserID.generate()
        val bia = UserID.generate()
        val caio = UserID.generate()
        coEvery { outbox.claimPending(now, 50, Duration.ofMinutes(5), DefaultDeliverOutboxUseCase.MAX_ATTEMPTS) } returns
            listOf(OutboxMessage(1, ana, "oi Ana", attempts = 0), OutboxMessage(2, bia, "oi Bia", attempts = 2), OutboxMessage(3, caio, "oi Caio", attempts = 0))
        coEvery { context(anyRaise()) { pushSender.sendTo(ana, "oi Ana") } } returns Unit
        coEvery { context(anyRaise()) { pushSender.sendTo(bia, "oi Bia") } } answers { firstArg<Raise<NotificationError>>().raise(PushFailed("OneSignal answered 400")) }
        coEvery { context(anyRaise()) { pushSender.sendTo(caio, "oi Caio") } } throws IllegalStateException("OneSignal down")

        DefaultDeliverOutboxUseCase(outbox, pushSender, Clock.fixed(now, ZoneOffset.UTC)).execute() shouldBe DeliverOutboxOutput(1)

        coVerify { outbox.delivered(1) }
        coVerify { outbox.failed(2, now.plus(Duration.ofMinutes(2))) }
        coVerify { outbox.failed(3, now.plus(Duration.ofSeconds(30))) }
        coVerify(exactly = 0) { outbox.delivered(2) }
    }

    test("doubles the retry delay up to a ceiling") {
        val deliver = DefaultDeliverOutboxUseCase(mockk(), mockk(), Clock.fixed(now, ZoneOffset.UTC))

        deliver.retryDelay(1) shouldBe Duration.ofSeconds(30)
        deliver.retryDelay(3) shouldBe Duration.ofMinutes(2)
        deliver.retryDelay(10) shouldBe Duration.ofHours(1)
    }
})
