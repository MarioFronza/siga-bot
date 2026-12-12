package br.com.mariofronza.sigabot.application.sync.request

import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class RequestSyncUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("marks the requested sync as pending") {
            val ana = Fixtures.signUp("ana@test.com")

            DefaultRequestSyncUseCase(Fixtures.syncJobs, Fixtures.clock).execute(RequestSyncCommand(ana, SyncScope.Everything))

            Fixtures.syncJobs.statusOf(ana, Fixtures.now).shouldNotBeNull().pending shouldBe true
        }
    }
}
