package br.com.mariofronza.sigabot.domain.validation.handler

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.validation.Validator

object ThrowsValidationHandler {

    fun validate(validator: Validator) {
        recover({ Notification.validate(validator) }) { throw IllegalArgumentException(it.errors.head.message) }
    }
}
