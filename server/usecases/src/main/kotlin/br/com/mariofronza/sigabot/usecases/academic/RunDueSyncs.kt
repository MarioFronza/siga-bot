package br.com.mariofronza.sigabot.usecases.academic

import br.com.mariofronza.sigabot.usecases.academic.port.SyncFailureReason
import br.com.mariofronza.sigabot.usecases.academic.port.SyncJob
import br.com.mariofronza.sigabot.usecases.academic.port.SyncObserver
import br.com.mariofronza.sigabot.usecases.academic.port.SyncQueue
import br.com.mariofronza.sigabot.usecases.academic.port.SyncScope
import br.com.mariofronza.sigabot.usecases.identity.port.UserRepository
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.entity.error.AcademicSystemError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import org.slf4j.LoggerFactory
import java.time.Clock
import java.time.Duration

class RunDueSyncs(
    private val queue: SyncQueue,
    private val users: UserRepository,
    private val syncStudentGrades: SyncStudentGrades,
    private val observer: SyncObserver,
    private val clock: Clock,
    private val settings: Settings = Settings(),
) {

    data class Settings(
        val interval: Duration = Duration.ofHours(1),
        val concurrency: Int = 8,
        val lease: Duration = Duration.ofMinutes(10),
        val firstRetry: Duration = Duration.ofMinutes(5),
        val maxRetry: Duration = Duration.ofHours(6),
    )

    private val slots = Semaphore(settings.concurrency)

    /** Claims as many due jobs as there are free slots and syncs each one in [workers]. Returns how many it claimed. */
    suspend operator fun invoke(scope: SyncScope, workers: CoroutineScope): Int {
        var free = 0
        while (slots.tryAcquire()) free++
        if (free == 0) return 0
        val jobs = try {
            queue.claimDue(clock.instant(), free, settings.lease)
        } catch (e: Throwable) {
            repeat(free) { slots.release() }
            throw e
        }
        repeat(free - jobs.size) { slots.release() }
        jobs.forEach { job ->
            workers.launch {
                try {
                    run(job, scope)
                } finally {
                    slots.release()
                }
            }
        }
        return jobs.size
    }

    private suspend fun run(job: SyncJob, scope: SyncScope) {
        val started = clock.instant()
        recover(
            {
                val student = checkNotNull(users.findById(job.userId)) { "User ${job.userId} is gone" }
                syncStudentGrades(student, job.requested ?: scope)
                observer.synced(Duration.between(started, clock.instant()))
                val finished = clock.instant()
                queue.completed(job.userId, finished, finished.plus(settings.interval), job.requested)
            },
            { error: AcademicSystemError ->
                logger.warn("Sync failed for user {} (attempt {}): {}", job.userId, job.attempts + 1, error)
                failed(job, SyncFailureReason.of(error))
            },
            { e: Throwable ->
                logger.warn("Sync failed for user {} (attempt {})", job.userId, job.attempts + 1, e)
                failed(job, SyncFailureReason.UNKNOWN)
            },
        )
    }

    private suspend fun failed(job: SyncJob, reason: SyncFailureReason) {
        observer.failed(reason)
        when (reason) {
            SyncFailureReason.INVALID_CREDENTIAL -> queue.credentialRejected(job.userId)
            else -> queue.failed(job.userId, reason, clock.instant().plus(retryDelay(job.attempts + 1)))
        }
    }

    internal fun retryDelay(attempt: Int): Duration {
        val doublings = (attempt - 1).coerceIn(0, 20)
        return settings.firstRetry.multipliedBy(1L shl doublings).coerceAtMost(settings.maxRetry)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(RunDueSyncs::class.java)
    }
}
