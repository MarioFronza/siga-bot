package br.com.mariofronza.sigabot.application.sync.student

import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.FakeSiga
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.LocalDate

@Tags("IntegrationTest")
class SyncStudentUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val siga = FakeSiga()
        val syncStudent = DefaultSyncStudentUseCase(
            Fixtures.users, Fixtures.enrollments, listOf(siga), Fixtures.cipher, Fixtures.outbox, Fixtures.notifications, Fixtures.transaction,
        )

        test("stores what SIGA reports and announces a new grade") {
            val ana = Fixtures.users.findById(Fixtures.signUp("ana@test.com")).shouldNotBeNull()
            siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(null)))
            syncStudent.execute(SyncStudentCommand(ana, SyncScope.Latest)).success() shouldBe SyncStudentOutput(listOf(Fixtures.period))

            siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(9.5)))
            syncStudent.execute(SyncStudentCommand(ana, SyncScope.Latest)).success()

            Fixtures.users.findById(ana.id).shouldNotBeNull().fullName shouldBe "Ana Souza"
            Fixtures.enrollments.findAll(ana.id, Fixtures.period).single().grade?.value shouldBe 9.5
            val notification = Fixtures.notifications.findByRecipient(ana.id, SearchQuery(0, 20)).items.single()
            notification.kind shouldBe NotificationKind.GRADE_POSTED
            notification.period shouldBe Fixtures.period
            notification.message shouldBe "Ana, você possui uma nota nova da matéria Banco de Dados"
            Fixtures.outbox.countPending(10) shouldBe 1
        }

        test("keeps the partial grades of a subject SIGA could not read and announces a new assessment grade") {
            val ana = Fixtures.users.findById(Fixtures.signUp("ana@test.com")).shouldNotBeNull()
            fun partial(grade: Double?) = PartialGrades(listOf(Assessment("T2", "Trabalho 2", LocalDate.of(2026, 4, 14), grade?.let(::Grade), Grade(6.9))), null)
            fun sigaShows(partialGrades: PartialGrades?) {
                siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(null), partialGrades))
            }
            sigaShows(partial(null))
            syncStudent.execute(SyncStudentCommand(ana, SyncScope.Latest)).success()
            sigaShows(null)
            syncStudent.execute(SyncStudentCommand(ana, SyncScope.Latest)).success()

            Fixtures.enrollments.findAll(ana.id, Fixtures.period).single().partialGrades shouldBe partial(null)

            sigaShows(partial(8.0))
            syncStudent.execute(SyncStudentCommand(ana, SyncScope.Latest)).success()

            Fixtures.enrollments.findAll(ana.id, Fixtures.period).single().partialGrades shouldBe partial(8.0)
            Fixtures.notifications.findByRecipient(ana.id, SearchQuery(0, 20)).items.single().message shouldBe
                "Saiu sua nota em Trabalho 2 de Banco de Dados: 8,0"
            Fixtures.outbox.countPending(10) shouldBe 1
        }
    }
}
