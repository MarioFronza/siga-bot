package br.com.mariofronza.sigabot.usecases.notification.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.entity.error.NotificationError
import br.com.mariofronza.sigabot.entity.user.UserId

interface PushSender {

    context(_: Raise<NotificationError>)
    suspend fun sendToAll(message: String)

    context(_: Raise<NotificationError>)
    suspend fun sendTo(recipient: UserId, message: String)
}
