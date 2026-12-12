package br.com.mariofronza.sigabot.application.notification.deliver

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.notification.OutboxMessage
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import org.slf4j.LoggerFactory
import java.time.Clock
import java.time.Duration

class DefaultDeliverOutboxUseCase(
    private val outbox: PushOutboxGateway,
    private val push: PushGateway,
    private val clock: Clock,
    private val settings: Settings = Settings(),
) : DeliverOutboxUseCase() {

    data class Settings(
        val batchSize: Int = 50,
        val lease: Duration = Duration.ofMinutes(5),
        val firstRetry: Duration = Duration.ofSeconds(30),
        val maxRetry: Duration = Duration.ofHours(1),
    )

    override suspend fun execute() =
        DeliverOutboxOutput(outbox.claimPending(clock.instant(), settings.batchSize, settings.lease, MAX_ATTEMPTS).count { deliver(it) })

    private suspend fun deliver(message: OutboxMessage): Boolean = recover(
        {
            push.sendTo(message.recipient, message.message)
            outbox.delivered(message.id)
            true
        },
        { error: NotificationError ->
            logger.warn("Push {} failed (attempt {}), it stays in the outbox: {}", message.id, message.attempts + 1, error)
            retry(message)
        },
        { e: Throwable ->
            logger.warn("Push {} failed (attempt {}), it stays in the outbox", message.id, message.attempts + 1, e)
            retry(message)
        },
    )

    private suspend fun retry(message: OutboxMessage): Boolean {
        outbox.failed(message.id, clock.instant().plus(retryDelay(message.attempts + 1)))
        return false
    }

    internal fun retryDelay(attempt: Int): Duration {
        val doublings = (attempt - 1).coerceIn(0, 20)
        return settings.firstRetry.multipliedBy(1L shl doublings).coerceAtMost(settings.maxRetry)
    }

    companion object {
        const val MAX_ATTEMPTS = 10
        private val logger = LoggerFactory.getLogger(DefaultDeliverOutboxUseCase::class.java)
    }
}
