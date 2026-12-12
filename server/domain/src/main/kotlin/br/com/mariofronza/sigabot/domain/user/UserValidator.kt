package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.RaiseAccumulate
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator
import br.com.mariofronza.sigabot.domain.validation.field
import br.com.mariofronza.sigabot.domain.validation.notBlank

class UserValidator(private val email: String, private val password: String) : Validator() {

    context(errors: RaiseAccumulate<Error>)
    override fun validate() {
        errors.accumulating { field("email") { Email.parse(email) } }
        errors.accumulating { field("password") { notBlank(password) } }
    }
}
