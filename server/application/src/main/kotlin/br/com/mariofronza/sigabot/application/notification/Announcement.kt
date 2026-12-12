package br.com.mariofronza.sigabot.application.notification

import arrow.core.nonEmptyListOf
import arrow.core.raise.Raise
import arrow.core.raise.context.withError
import br.com.mariofronza.sigabot.domain.error.InvalidInput
import br.com.mariofronza.sigabot.domain.error.atMost
import br.com.mariofronza.sigabot.domain.error.field
import br.com.mariofronza.sigabot.domain.error.notBlank

private const val MAX_MESSAGE_LENGTH = 500

context(_: Raise<InvalidInput>)
internal fun announcement(message: String): String =
    withError({ invalid -> InvalidInput(nonEmptyListOf(invalid)) }) {
        field("message") { atMost(MAX_MESSAGE_LENGTH, notBlank(message)) }
    }
