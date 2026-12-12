package br.com.mariofronza.sigabot.domain.notification

import arrow.core.raise.RaiseAccumulate
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.Validator
import br.com.mariofronza.sigabot.domain.validation.atMost
import br.com.mariofronza.sigabot.domain.validation.field
import br.com.mariofronza.sigabot.domain.validation.notBlank

class NotificationValidator(private val message: String) : Validator() {

    context(errors: RaiseAccumulate<Error>)
    override fun validate() {
        errors.accumulating { field("message") { atMost(MAX_MESSAGE_LENGTH, notBlank(message)) } }
    }

    companion object {
        const val MAX_MESSAGE_LENGTH = 500
    }
}
