package br.com.mariofronza.sigabot.application.academic.port

import java.time.Duration

interface SyncObserver {

    fun synced(duration: Duration)

    fun failed(reason: SyncFailureReason)
}
