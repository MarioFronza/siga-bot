package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.ValueObject

@JvmInline
value class Grade(val value: Double) : ValueObject {

    init {
        require(value >= 0) { "Grade $value cannot be negative" }
    }
}
