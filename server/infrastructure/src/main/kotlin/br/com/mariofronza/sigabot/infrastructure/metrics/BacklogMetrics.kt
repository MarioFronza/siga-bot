package br.com.mariofronza.sigabot.infrastructure.metrics

import br.com.mariofronza.sigabot.usecases.academic.port.SyncQueue
import br.com.mariofronza.sigabot.usecases.notification.DeliverOutbox
import br.com.mariofronza.sigabot.usecases.notification.port.Outbox
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.MeterBinder
import java.time.Clock
import java.util.concurrent.atomic.AtomicLong

/**
 * Gauges read the last counts [refresh] stored, because a Prometheus scrape cannot suspend on the database.
 */
class BacklogMetrics(
    private val queue: SyncQueue,
    private val outbox: Outbox,
    private val clock: Clock,
) : MeterBinder {

    private val queueDue = AtomicLong()
    private val outboxPending = AtomicLong()

    suspend fun refresh() {
        queueDue.set(queue.countDue(clock.instant()))
        outboxPending.set(outbox.countPending(DeliverOutbox.MAX_ATTEMPTS))
    }

    override fun bindTo(registry: MeterRegistry) {
        Gauge.builder("siga.sync.queue.due") { queueDue.get().toDouble() }.register(registry)
        Gauge.builder("siga.outbox.pending") { outboxPending.get().toDouble() }.register(registry)
    }
}
