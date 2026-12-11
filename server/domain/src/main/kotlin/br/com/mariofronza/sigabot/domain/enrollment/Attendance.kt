package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.ValueObject

@JvmInline
value class Attendance(val percentage: Double) : ValueObject {

    init {
        require(percentage in 0.0..100.0) { "Attendance $percentage% is outside 0-100%" }
    }
}
