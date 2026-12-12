package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.dto

import br.com.mariofronza.sigabot.domain.sync.SyncScope

data class SemesterResultsExtractionInput(
    val sigaCredentialInput: SigaCredentialInput,
    val scope: SyncScope,
)

data class SigaCredentialInput(
    val cpf: String,
    val password: String,
)
