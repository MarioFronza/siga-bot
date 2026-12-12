package br.com.mariofronza.sigabot.domain.institution

data class Institution(
    val code: InstitutionCode,
    val name: String,
    val gradeScaleMax: Double,
)
