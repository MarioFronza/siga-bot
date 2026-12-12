package br.com.mariofronza.sigabot.domain.sync

import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Duration
import java.time.Instant

interface SyncJobGateway {

    suspend fun enqueue(userId: UserID, runAt: Instant)

    suspend fun request(userId: UserID, scope: SyncScope, runAt: Instant)

    suspend fun claimDue(now: Instant, limit: Int, lease: Duration): List<SyncJob>

    suspend fun completed(userId: UserID, syncedAt: Instant, nextRunAt: Instant, fulfilled: SyncScope?)

    suspend fun failed(userId: UserID, reason: SyncFailureReason, retryAt: Instant)

    suspend fun credentialRejected(userId: UserID)

    suspend fun countDue(now: Instant): Long

    suspend fun statusOf(userId: UserID, now: Instant): SyncStatus?
}
