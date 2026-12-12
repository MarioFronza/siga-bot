package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class ListEnrollmentsUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("lists the enrollments of a term") {
            val ana = Fixtures.signUp("ana@test.com")
            Fixtures.enrollments.save(Enrollment.record(ana, Fixtures.offering("Banco de Dados"), null, Fixtures.outcome(9.5)))

            DefaultListEnrollmentsUseCase(Fixtures.enrollments).execute(ListEnrollmentsCommand(ana, 2026, 1)) shouldBe
                listOf(EnrollmentListOutput("Banco de Dados", "ESO-1", 72, 9.5, 2, 95.0, "Aprovado"))
        }
    }
}
