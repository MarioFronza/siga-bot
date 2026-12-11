package br.com.mariofronza.sigabot.domain.notification

import br.com.mariofronza.sigabot.domain.user.UserID
import java.time.Duration
import java.time.Instant

interface PushOutboxGateway {

    suspend fun add(recipient: UserID, message: String)

    suspend fun claimPending(now: Instant, limit: Int, lease: Duration, maxAttempts: Int): List<OutboxMessage>

    suspend fun delivered(id: Long)

    suspend fun failed(id: Long, retryAt: Instant)

    suspend fun countPending(maxAttempts: Int): Long
}

data class OutboxMessage(val id: Long, val recipient: UserID, val message: String, val attempts: Int)
