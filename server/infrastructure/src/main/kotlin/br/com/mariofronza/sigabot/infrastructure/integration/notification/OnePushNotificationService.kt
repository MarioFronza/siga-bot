package br.com.mariofronza.sigabot.infrastructure.integration.notification

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.notification.port.PushSender
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.exceptions.PushFailed
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalRejectedException
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalService
import java.io.IOException

class OnePushNotificationService(
    private val oneSignalService: OneSignalService
) : PushSender {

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
