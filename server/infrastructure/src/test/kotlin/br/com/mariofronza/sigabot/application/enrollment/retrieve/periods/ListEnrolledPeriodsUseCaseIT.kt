package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class ListEnrolledPeriodsUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("lists the periods a student is enrolled in, newest first") {
            val ana = Fixtures.signUp("ana@test.com")
            listOf(AcademicPeriod(2025, 2), AcademicPeriod(2026, 1)).forEach { period ->
                Fixtures.enrollments.save(Enrollment.record(ana, Fixtures.offering("Banco de Dados $period", period), null, Fixtures.outcome(8.0)))
            }

            DefaultListEnrolledPeriodsUseCase(Fixtures.enrollments).execute(ListEnrolledPeriodsCommand(ana)) shouldBe
                listOf(EnrolledPeriodOutput(2026, 1), EnrolledPeriodOutput(2025, 2))
        }
    }
}
