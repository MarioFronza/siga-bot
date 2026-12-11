package br.com.mariofronza.sigabot.application.notification.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.user.UserID

interface PushSender {

    context(_: Raise<NotificationError>)
    suspend fun sendToAll(message: String)

    context(_: Raise<NotificationError>)
    suspend fun sendTo(recipient: UserID, message: String)
}
