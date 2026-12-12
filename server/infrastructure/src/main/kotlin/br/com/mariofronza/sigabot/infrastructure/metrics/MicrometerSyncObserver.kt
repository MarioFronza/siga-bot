package br.com.mariofronza.sigabot.infrastructure.metrics

import br.com.mariofronza.sigabot.application.academic.port.SyncFailureReason
import br.com.mariofronza.sigabot.application.academic.port.SyncObserver
import io.micrometer.core.instrument.MeterRegistry
import java.time.Duration

class MicrometerSyncObserver(
    private val registry: MeterRegistry,
) : SyncObserver {

    override fun synced(duration: Duration) {
        registry.timer("siga.sync.duration").record(duration)
    }

    override fun failed(reason: SyncFailureReason) {
        registry.counter("siga.sync.failures", "reason", reason.name).increment()
    }
}
