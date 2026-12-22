package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.RaiseAccumulate
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator
import br.com.mariofronza.sigabot.domain.validation.atLeast
import br.com.mariofronza.sigabot.domain.validation.field

class NewPasswordValidator(private val password: String) : Validator() {

    context(errors: RaiseAccumulate<Error>)
    override fun validate() {
        errors.accumulating { field("password") { atLeast(MIN_LENGTH, password) } }
    }

    private companion object {
        const val MIN_LENGTH = 8
    }
}
