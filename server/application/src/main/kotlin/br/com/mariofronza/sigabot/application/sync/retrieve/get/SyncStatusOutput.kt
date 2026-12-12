package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncStatus
import java.time.Instant

data class SyncStatusOutput(
    val lastSyncedAt: Instant?,
    val nextRunAt: Instant,
    val running: Boolean,
    val pending: Boolean,
    val attempts: Int,
    val lastErrorReason: SyncFailureReason?,
) {

    companion object {
        fun from(status: SyncStatus) = SyncStatusOutput(
            status.lastSyncedAt,
            status.nextRunAt,
            status.running,
            status.pending,
            status.attempts,
            status.lastErrorReason,
        )
    }
}
