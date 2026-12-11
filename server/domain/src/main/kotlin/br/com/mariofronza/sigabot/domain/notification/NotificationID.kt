package br.com.mariofronza.sigabot.domain.notification

import br.com.mariofronza.sigabot.domain.Identifier

@JvmInline
value class NotificationID(val value: Long) : Identifier {

    override fun toString() = value.toString()
}
