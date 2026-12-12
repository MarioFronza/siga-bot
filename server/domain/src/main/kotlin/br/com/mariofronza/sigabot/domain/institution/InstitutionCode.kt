package br.com.mariofronza.sigabot.domain.institution

import br.com.mariofronza.sigabot.domain.Identifier

@JvmInline
value class InstitutionCode(val value: String) : Identifier {

    init {
        require(value.isNotBlank()) { "Institution code cannot be blank" }
    }

    override fun toString() = value

    companion object {
        val UDESC = InstitutionCode("udesc")
    }
}
