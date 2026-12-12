package br.com.mariofronza.sigabot.application.notification.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.error.NotificationError
import br.com.mariofronza.sigabot.domain.user.UserId

interface PushSender {

    context(_: Raise<NotificationError>)
    suspend fun sendToAll(message: String)

    context(_: Raise<NotificationError>)
    suspend fun sendTo(recipient: UserId, message: String)
}
