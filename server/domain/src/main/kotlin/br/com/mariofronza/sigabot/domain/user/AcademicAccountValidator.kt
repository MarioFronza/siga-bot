package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.RaiseAccumulate
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator
import br.com.mariofronza.sigabot.domain.validation.field
import br.com.mariofronza.sigabot.domain.validation.notBlank

class AcademicAccountValidator(
    private val cpf: String,
    private val password: String,
    private val passwordField: String = "password",
) : Validator() {

    context(errors: RaiseAccumulate<Error>)
    override fun validate() {
        errors.accumulating { field("cpf") { Cpf.parse(cpf) } }
        errors.accumulating { field(passwordField) { notBlank(password) } }
    }
}
