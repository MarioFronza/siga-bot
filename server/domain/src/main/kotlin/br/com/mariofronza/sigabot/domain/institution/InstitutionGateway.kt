package br.com.mariofronza.sigabot.domain.institution

interface InstitutionGateway {

    suspend fun findByCode(code: InstitutionCode): Institution?
}
