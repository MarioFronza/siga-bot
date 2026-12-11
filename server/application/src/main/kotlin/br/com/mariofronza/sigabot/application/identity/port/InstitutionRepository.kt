package br.com.mariofronza.sigabot.application.identity.port

import br.com.mariofronza.sigabot.domain.institution.Institution
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode

interface InstitutionRepository {

    suspend fun findByCode(code: InstitutionCode): Institution?
}
