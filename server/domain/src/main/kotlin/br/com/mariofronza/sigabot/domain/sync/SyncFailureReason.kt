package br.com.mariofronza.sigabot.domain.sync

import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.exceptions.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.exceptions.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.exceptions.SigaUnavailable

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
