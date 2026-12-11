package br.com.mariofronza.sigabot.domain.sync

import br.com.mariofronza.sigabot.domain.error.AcademicSystemError
import br.com.mariofronza.sigabot.domain.error.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.error.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.error.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.error.SigaUnavailable

enum class SyncFailureReason {
    INVALID_CREDENTIAL,
    SIGA_UNAVAILABLE,
    SIGA_CHANGED,
    UNKNOWN,
    ;

    companion object {
        fun of(error: AcademicSystemError) = when (error) {
            SigaCredentialRejected -> INVALID_CREDENTIAL
            is SigaUnavailable -> SIGA_UNAVAILABLE
            is SigaLayoutChanged -> SIGA_CHANGED
            is SigaPeriodNotFound -> UNKNOWN
        }
    }
}
