package br.com.mariofronza.sigabot.infrastructure.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.exceptions.PushFailed
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.notification.onesignal.OneSignalRejectedException
import br.com.mariofronza.sigabot.infrastructure.notification.onesignal.OneSignalService
import java.io.IOException

class OneSignalPushGateway(
    private val oneSignalService: OneSignalService
) : PushGateway {

    context(failure: Raise<NotificationError>)
    override suspend fun sendToAll(message: String) = pushing { oneSignalService.sendMessageToAllUsers(message) }

    context(failure: Raise<NotificationError>)
    override suspend fun sendTo(recipient: UserID, message: String) =
        pushing { oneSignalService.sendMessageToUser(recipient.toString(), message) }

    context(failure: Raise<NotificationError>)
    private inline fun pushing(send: () -> Unit) {
        try {
            send()
        } catch (e: OneSignalRejectedException) {
            failure.raise(PushFailed(e.message.orEmpty()))
        } catch (e: IOException) {
            failure.raise(PushFailed("OneSignal did not answer: $e"))
        }
    }
}
