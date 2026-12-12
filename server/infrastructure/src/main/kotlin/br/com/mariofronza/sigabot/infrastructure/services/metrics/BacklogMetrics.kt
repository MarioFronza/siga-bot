package br.com.mariofronza.sigabot.infrastructure.services.metrics

import br.com.mariofronza.sigabot.application.notification.deliver.DefaultDeliverOutboxUseCase
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.MeterBinder
import java.time.Clock
import java.util.concurrent.atomic.AtomicLong

class BacklogMetrics(
    private val queue: SyncJobGateway,
    private val outbox: PushOutboxGateway,
    private val clock: Clock,
) : MeterBinder {

    private val queueDue = AtomicLong()
    private val outboxPending = AtomicLong()

    suspend fun refresh() {
        queueDue.set(queue.countDue(clock.instant()))
        outboxPending.set(outbox.countPending(DefaultDeliverOutboxUseCase.MAX_ATTEMPTS))
    }

    override fun bindTo(registry: MeterRegistry) {
        Gauge.builder("siga.sync.queue.due") { queueDue.get().toDouble() }.register(registry)
        Gauge.builder("siga.outbox.pending") { outboxPending.get().toDouble() }.register(registry)
    }
}
