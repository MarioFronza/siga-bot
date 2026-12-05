package br.com.mariofronza.sigabot.app

import com.onesignal.OneSignal

object OneSignalPush : Push {
    override fun login(externalId: String) = OneSignal.login(externalId)

    override fun logout() = OneSignal.logout()

    override suspend fun requestPermission() {
        OneSignal.Notifications.requestPermission(false)
    }
}
