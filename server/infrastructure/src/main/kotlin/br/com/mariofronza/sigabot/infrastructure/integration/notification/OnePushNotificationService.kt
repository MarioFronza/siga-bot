package br.com.mariofronza.sigabot.infrastructure.integration.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.entity.error.NotificationError
import br.com.mariofronza.sigabot.entity.error.PushFailed
import br.com.mariofronza.sigabot.entity.user.UserId
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalRejectedException
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalService
import br.com.mariofronza.sigabot.usecases.notification.port.PushSender
import java.io.IOException

class OnePushNotificationService(
    private val oneSignalService: OneSignalService
) : PushSender {

    context(failure: Raise<NotificationError>)
    override suspend fun sendToAll(message: String) = pushing { oneSignalService.sendMessageToAllUsers(message) }

    context(failure: Raise<NotificationError>)
    override suspend fun sendTo(recipient: UserId, message: String) =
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
