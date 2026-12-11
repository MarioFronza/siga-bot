package br.com.mariofronza.sigabot.domain.session

import br.com.mariofronza.sigabot.domain.Identifier
import java.util.UUID

@JvmInline
value class SessionID(val value: UUID) : Identifier {

    override fun toString() = value.toString()

    companion object {
        fun generate() = SessionID(UUID.randomUUID())
    }
}
