package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.Raise
import arrow.core.raise.context.ensure
import br.com.mariofronza.sigabot.domain.ValueObject
import br.com.mariofronza.sigabot.domain.validation.notBlank

@JvmInline
value class Email private constructor(val value: String) : ValueObject {

    override fun toString() = value

    companion object {
        private val wellFormed = Regex("^[^@\\s]+@[^@\\s]+$")

        fun of(raw: String): Email {
            val normalized = raw.trim().lowercase()
            require('@' in normalized) { "Email must have an @" }
            return Email(normalized)
        }

        context(_: Raise<String>)
        fun parse(raw: String): Email {
            notBlank(raw)
            ensure(wellFormed.matches(raw)) { "must be a well-formed email address" }
            return of(raw)
        }
    }
}
