package br.com.mariofronza.sigabot.domain.passwordreset

import br.com.mariofronza.sigabot.domain.Identifier
import java.util.UUID

@JvmInline
value class PasswordResetID(val value: UUID) : Identifier {

    override fun toString() = value.toString()

    companion object {
        fun generate() = PasswordResetID(UUID.randomUUID())
    }
}
