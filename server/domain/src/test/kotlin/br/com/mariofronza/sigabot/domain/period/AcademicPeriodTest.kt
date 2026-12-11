package br.com.mariofronza.sigabot.domain.period

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe

class AcademicPeriodTest : FunSpec({

    test("parses the period SIGA shows") {
        AcademicPeriod.parse("2026/2") shouldBe AcademicPeriod(2026, 2)
    }

    test("orders periods by year then term") {
        AcademicPeriod(2025, 2) shouldBeLessThan AcademicPeriod(2026, 1)
        AcademicPeriod(2026, 1) shouldBeLessThan AcademicPeriod(2026, 2)
    }

    test("rejects a period SIGA would never show") {
        shouldThrow<IllegalArgumentException> { AcademicPeriod.parse("2026") }
        shouldThrow<IllegalArgumentException> { AcademicPeriod(2026, 0) }
    }
})
