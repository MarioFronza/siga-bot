package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.Raise
import arrow.core.raise.context.ensure
import br.com.mariofronza.sigabot.domain.ValueObject
import br.com.mariofronza.sigabot.domain.validation.notBlank

@JvmInline
value class Cpf private constructor(val value: String) : ValueObject {

    companion object {
        fun of(raw: String): Cpf {
            val digits = raw.filter(Char::isDigit)
            require(digits.isNotEmpty()) { "CPF must have digits" }
            return Cpf(digits)
        }

        context(_: Raise<String>)
        fun parse(raw: String): Cpf {
            notBlank(raw)
            ensure(raw.any(Char::isDigit)) { "must have digits" }
            return of(raw)
        }
    }
}
