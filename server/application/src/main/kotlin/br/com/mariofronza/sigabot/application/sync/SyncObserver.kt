package br.com.mariofronza.sigabot.application.sync

import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import java.time.Duration

interface SyncObserver {

    fun synced(duration: Duration)

    fun failed(reason: SyncFailureReason)
}
