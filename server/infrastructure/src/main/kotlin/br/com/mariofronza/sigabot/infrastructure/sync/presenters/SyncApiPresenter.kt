package br.com.mariofronza.sigabot.infrastructure.sync.presenters

import br.com.mariofronza.sigabot.api.SyncFailureReason as SyncFailureReasonResponse
import br.com.mariofronza.sigabot.api.SyncStatus as SyncStatusResponse
import br.com.mariofronza.sigabot.application.sync.retrieve.get.SyncStatusOutput
import kotlin.time.toKotlinInstant

fun SyncStatusOutput.toApi() = SyncStatusResponse(
    lastSyncedAt = lastSyncedAt?.toKotlinInstant(),
    nextRunAt = nextRunAt.toKotlinInstant(),
    running = running,
    pending = pending,
    attempts = attempts,
    lastErrorReason = lastErrorReason?.let { SyncFailureReasonResponse.valueOf(it.name) },
)
