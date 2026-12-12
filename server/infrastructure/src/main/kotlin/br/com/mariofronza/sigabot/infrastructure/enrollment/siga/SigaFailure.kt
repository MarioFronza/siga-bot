package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.exceptions.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.exceptions.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.exceptions.SigaUnavailable

internal sealed class SigaFailure(val error: AcademicSystemError) : RuntimeException(error.toString()) {
    class CredentialRejected : SigaFailure(SigaCredentialRejected)
    class Unavailable(reason: String) : SigaFailure(SigaUnavailable(reason))
    class LayoutChanged(reason: String) : SigaFailure(SigaLayoutChanged(reason))
    class PeriodNotFound(period: String) : SigaFailure(SigaPeriodNotFound(period))
}
