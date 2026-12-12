package br.com.mariofronza.sigabot.application.notification.port

import br.com.mariofronza.sigabot.domain.user.UserId
import java.time.Duration
import java.time.Instant

interface Outbox {

    suspend fun add(recipient: UserId, message: String)

    suspend fun claimPending(now: Instant, limit: Int, lease: Duration, maxAttempts: Int): List<OutboxMessage>

    suspend fun delivered(id: Long)

    suspend fun failed(id: Long, retryAt: Instant)

    suspend fun countPending(maxAttempts: Int): Long
}

data class OutboxMessage(val id: Long, val recipient: UserId, val message: String, val attempts: Int)
