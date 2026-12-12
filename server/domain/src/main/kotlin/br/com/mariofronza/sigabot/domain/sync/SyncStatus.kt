package br.com.mariofronza.sigabot.domain.sync

import java.time.Instant

data class SyncStatus(
    val lastSyncedAt: Instant?,
    val nextRunAt: Instant,
    val running: Boolean,
    val pending: Boolean,
    val attempts: Int,
    val lastErrorReason: SyncFailureReason?,
)
