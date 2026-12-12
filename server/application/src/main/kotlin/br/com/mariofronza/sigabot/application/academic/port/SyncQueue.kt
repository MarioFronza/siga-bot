package br.com.mariofronza.sigabot.application.academic.port

import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncJob
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.sync.SyncStatus
import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Duration
import java.time.Instant

interface SyncQueue {

    suspend fun enqueue(userId: UserID, runAt: Instant)

    suspend fun request(userId: UserID, scope: SyncScope, runAt: Instant)

    suspend fun claimDue(now: Instant, limit: Int, lease: Duration): List<SyncJob>

    suspend fun completed(userId: UserID, syncedAt: Instant, nextRunAt: Instant, fulfilled: SyncScope?)

    suspend fun failed(userId: UserID, reason: SyncFailureReason, retryAt: Instant)

    suspend fun credentialRejected(userId: UserID)

    suspend fun countDue(now: Instant): Long

    suspend fun statusOf(userId: UserID, now: Instant): SyncStatus?
}
