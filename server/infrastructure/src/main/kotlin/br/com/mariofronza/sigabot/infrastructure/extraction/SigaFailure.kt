package br.com.mariofronza.sigabot.infrastructure.extraction

import br.com.mariofronza.sigabot.domain.error.AcademicSystemError
import br.com.mariofronza.sigabot.domain.error.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.error.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.error.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.error.SigaUnavailable

internal sealed class SigaFailure(val error: AcademicSystemError) : RuntimeException(error.toString()) {
    class CredentialRejected : SigaFailure(SigaCredentialRejected)
    class Unavailable(reason: String) : SigaFailure(SigaUnavailable(reason))
    class LayoutChanged(reason: String) : SigaFailure(SigaLayoutChanged(reason))
    class PeriodNotFound(period: String) : SigaFailure(SigaPeriodNotFound(period))
}
