package br.com.mariofronza.sigabot.infrastructure.services.metrics

import br.com.mariofronza.sigabot.application.notification.deliver.DefaultDeliverOutboxUseCase
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.mockk.coEvery
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class BacklogMetricsTest : FunSpec({

    test("reports the backlog counted on the last refresh") {
        val now = Instant.parse("2026-11-20T12:00:00Z")
        val queue: SyncJobGateway = mockk()
        val outbox: PushOutboxGateway = mockk()
        coEvery { queue.countDue(now) } returns 3
        coEvery { outbox.countPending(DefaultDeliverOutboxUseCase.MAX_ATTEMPTS) } returns 5
        val registry = SimpleMeterRegistry()
        val backlog = BacklogMetrics(queue, outbox, Clock.fixed(now, ZoneOffset.UTC)).also { it.bindTo(registry) }

        backlog.refresh()

        registry.get("siga.sync.queue.due").gauge().value() shouldBe 3.0
        registry.get("siga.outbox.pending").gauge().value() shouldBe 5.0
    }
})
