package br.com.mariofronza.sigabot.application.academic

import br.com.mariofronza.sigabot.domain.exceptions.SigaCredentialRejected
import br.com.mariofronza.sigabot.domain.exceptions.SigaLayoutChanged
import br.com.mariofronza.sigabot.domain.exceptions.SigaPeriodNotFound
import br.com.mariofronza.sigabot.domain.exceptions.SigaUnavailable
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SyncFailureReasonTest : FunSpec({

    test("tells a rejected credential, an outage and a layout change apart") {
        SyncFailureReason.of(SigaCredentialRejected) shouldBe SyncFailureReason.INVALID_CREDENTIAL
        SyncFailureReason.of(SigaUnavailable("SIGA did not answer")) shouldBe SyncFailureReason.SIGA_UNAVAILABLE
        SyncFailureReason.of(SigaLayoutChanged("SIGA results have no table")) shouldBe SyncFailureReason.SIGA_CHANGED
    }

    test("calls a missing period unknown") {
        SyncFailureReason.of(SigaPeriodNotFound("2030/1")) shouldBe SyncFailureReason.UNKNOWN
    }
})
