package br.com.mariofronza.sigabot.domain.validation.handler

import arrow.core.NonEmptyList
import arrow.core.raise.Raise
import arrow.core.raise.accumulate
import arrow.core.raise.withError
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator

data class Notification(val errors: NonEmptyList<Error>) {

    companion object {
        context(raise: Raise<Notification>)
        fun validate(vararg validators: Validator) {
            raise.withError(::Notification) { accumulate { validators.forEach { it.validate() } } }
        }
    }
}
