package br.com.mariofronza.sigabot.application.academic.port

import br.com.mariofronza.sigabot.domain.error.AcademicSystemError
import br.com.mariofronza.sigabot.domain.error.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.error.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.error.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.error.SigaUnavailable
import br.com.mariofronza.sigabot.domain.user.UserId
import java.time.Duration
import java.time.Instant

interface SyncQueue {

    suspend fun enqueue(userId: UserId, runAt: Instant)

    suspend fun request(userId: UserId, scope: SyncScope, runAt: Instant)

    suspend fun claimDue(now: Instant, limit: Int, lease: Duration): List<SyncJob>

    suspend fun completed(userId: UserId, syncedAt: Instant, nextRunAt: Instant, fulfilled: SyncScope?)

    suspend fun failed(userId: UserId, reason: SyncFailureReason, retryAt: Instant)

    suspend fun credentialRejected(userId: UserId)

    suspend fun countDue(now: Instant): Long

    suspend fun statusOf(userId: UserId, now: Instant): SyncStatus?
}

data class SyncJob(val userId: UserId, val attempts: Int, val requested: SyncScope? = null)

data class SyncStatus(
    val lastSyncedAt: Instant?,
    val nextRunAt: Instant,
    val running: Boolean,
    val pending: Boolean,
    val attempts: Int,
    val lastErrorReason: SyncFailureReason?,
)

enum class SyncFailureReason {
    INVALID_CREDENTIAL,
    SIGA_UNAVAILABLE,
    SIGA_CHANGED,
    UNKNOWN,
    ;

    companion object {
        fun of(error: AcademicSystemError) = when (error) {
            SigaCredentialRejected -> INVALID_CREDENTIAL
            is SigaUnavailable -> SIGA_UNAVAILABLE
            is SigaLayoutChanged -> SIGA_CHANGED
            is SigaPeriodNotFound -> UNKNOWN
        }
    }
}
