package br.com.mariofronza.sigabot.application.sync.run

import br.com.mariofronza.sigabot.application.sync.SyncObserver
import br.com.mariofronza.sigabot.application.sync.student.DefaultSyncStudentUseCase
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.FakeSiga
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import java.time.Duration

@Tags("IntegrationTest")
class RunDueSyncsUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val siga = FakeSiga(results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(8.0))))
        val observer = object : SyncObserver {
            override fun synced(duration: Duration) = Unit
            override fun failed(reason: SyncFailureReason) = Unit
        }
        val syncStudent = DefaultSyncStudentUseCase(
            Fixtures.users, Fixtures.enrollments, listOf(siga), Fixtures.cipher, Fixtures.outbox, Fixtures.notifications, Fixtures.transaction,
        )
        val runDueSyncs = DefaultRunDueSyncsUseCase(Fixtures.syncJobs, Fixtures.users, syncStudent, observer, Fixtures.clock)

        test("syncs the students that are due and schedules their next sync") {
            val ana = Fixtures.signUp("ana@test.com")

            coroutineScope { runDueSyncs.execute(RunDueSyncsCommand(SyncScope.Latest, this)).claimed } shouldBe 1

            Fixtures.enrollments.findAll(ana, Fixtures.period).single().grade?.value shouldBe 8.0
            Fixtures.syncJobs.statusOf(ana, Fixtures.now).shouldNotBeNull().lastSyncedAt shouldBe Fixtures.now
        }
    }
}
