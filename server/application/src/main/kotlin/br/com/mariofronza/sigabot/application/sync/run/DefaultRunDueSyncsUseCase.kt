package br.com.mariofronza.sigabot.application.sync.run

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.application.sync.SyncObserver
import br.com.mariofronza.sigabot.application.sync.student.SyncStudentCommand
import br.com.mariofronza.sigabot.application.sync.student.SyncStudentUseCase
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncJob
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.UserGateway
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import org.slf4j.LoggerFactory
import java.time.Clock
import java.time.Duration

class DefaultRunDueSyncsUseCase(
    private val syncJobs: SyncJobGateway,
    private val users: UserGateway,
    private val syncStudent: SyncStudentUseCase,
    private val observer: SyncObserver,
    private val clock: Clock,
    private val settings: Settings = Settings(),
) : RunDueSyncsUseCase() {

    data class Settings(
        val interval: Duration = Duration.ofHours(1),
        val concurrency: Int = 8,
        val lease: Duration = Duration.ofMinutes(10),
        val firstRetry: Duration = Duration.ofMinutes(5),
        val maxRetry: Duration = Duration.ofHours(6),
    )

    private val slots = Semaphore(settings.concurrency)

    override suspend fun execute(input: RunDueSyncsCommand): RunDueSyncsOutput {
        var free = 0
        while (slots.tryAcquire()) free++
        if (free == 0) return RunDueSyncsOutput(0)
        val jobs = try {
            syncJobs.claimDue(clock.instant(), free, settings.lease)
        } catch (e: Throwable) {
            repeat(free) { slots.release() }
            throw e
        }
        repeat(free - jobs.size) { slots.release() }
        jobs.forEach { job ->
            input.workers.launch {
                try {
                    run(job, input.scope)
                } finally {
                    slots.release()
                }
            }
        }
        return RunDueSyncsOutput(jobs.size)
    }

    private suspend fun run(job: SyncJob, scope: SyncScope) {
        val started = clock.instant()
        recover(
            {
                val student = checkNotNull(users.findById(job.userId)) { "User ${job.userId} is gone" }
                syncStudent.execute(SyncStudentCommand(student, job.requested ?: scope)).bind()
                observer.synced(Duration.between(started, clock.instant()))
                val finished = clock.instant()
                syncJobs.completed(job.userId, finished, finished.plus(settings.interval), job.requested)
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
            SyncFailureReason.INVALID_CREDENTIAL -> syncJobs.credentialRejected(job.userId)
            else -> syncJobs.failed(job.userId, reason, clock.instant().plus(retryDelay(job.attempts + 1)))
        }
    }

    internal fun retryDelay(attempt: Int): Duration {
        val doublings = (attempt - 1).coerceIn(0, 20)
        return settings.firstRetry.multipliedBy(1L shl doublings).coerceAtMost(settings.maxRetry)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(DefaultRunDueSyncsUseCase::class.java)
    }
}
