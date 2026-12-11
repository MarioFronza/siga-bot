package br.com.mariofronza.sigabot.domain.institution

import br.com.mariofronza.sigabot.domain.AggregateRoot

data class Institution(
    override val id: InstitutionCode,
    val name: String,
    val gradeScaleMax: Double,
) : AggregateRoot<InstitutionCode>()
