package br.com.mariofronza.sigabot.e2e.sync

import br.com.mariofronza.sigabot.api.SyncRequest
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.application.sync.run.RunDueSyncsCommand
import br.com.mariofronza.sigabot.domain.enrollment.AcademicRecord
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.e2e.E2ESpec
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import io.kotest.core.annotation.Tags
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope

@Tags("E2ETest")
class SyncE2ETest : E2ESpec({

    test("syncs a student on request and shows the grades") {
        siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(9.5)))
        e2e {
            val ana = sigaBot()
            ana.signedUp(unique("ana"))

            ana.requestSync(SyncRequest.everything())
            ana.syncStatus().pending shouldBe true

            coroutineScope { app.syncUseCases.runDueSyncs.execute(RunDueSyncsCommand(SyncScope.Latest, this)) }

            ana.terms() shouldBe listOf(Term(2026, 1))
            ana.enrollments(Term(2026, 1)).single().finalGrade shouldBe 9.5
            ana.syncStatus().lastSyncedAt.shouldNotBeNull()
            ana.me().fullName shouldBe "Ana Souza"
        }
    }

    test("tells the term of a new grade in the inbox") {
        e2e {
            val ana = sigaBot()
            ana.signedUp(unique("ana"))
            siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(null)))
            coroutineScope { app.syncUseCases.runDueSyncs.execute(RunDueSyncsCommand(SyncScope.Latest, this)) }

            siga.results = listOf(AcademicRecord.Result(Fixtures.offering("Banco de Dados"), Fixtures.outcome(9.5)))
            ana.requestSync(SyncRequest.everything())
            coroutineScope { app.syncUseCases.runDueSyncs.execute(RunDueSyncsCommand(SyncScope.Latest, this)) }

            ana.notifications().content.single().term shouldBe Term(2026, 1)
        }
    }
})
