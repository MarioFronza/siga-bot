package br.com.mariofronza.sigabot.usecases.notification.port

import br.com.mariofronza.sigabot.entity.user.UserId

interface PushSender {

    suspend fun sendToAll(message: String)

    suspend fun sendTo(recipient: UserId, message: String)
}
