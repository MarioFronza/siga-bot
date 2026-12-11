package br.com.mariofronza.sigabot.domain.user

import br.com.mariofronza.sigabot.domain.Identifier
import java.security.SecureRandom
import java.time.Clock
import java.util.UUID

@JvmInline
value class UserID(val value: UUID) : Identifier {

    override fun toString() = value.toString()

    companion object {
        private val random = SecureRandom()

        fun generate(clock: Clock = Clock.systemUTC()): UserID {
            val millis = clock.millis()
            val mostSignificant = (millis shl 16) or 0x7000L or (random.nextLong() and 0x0FFFL)
            val leastSignificant = (random.nextLong() and 0x3FFFFFFFFFFFFFFFL) or Long.MIN_VALUE
            return UserID(UUID(mostSignificant, leastSignificant))
        }
    }
}
