package br.com.mariofronza.sigabot.infrastructure.notification.onesignal

class OneSignalRejectedException(status: Int, body: String) : RuntimeException("OneSignal answered $status: $body")
