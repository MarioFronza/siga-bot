package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class GetSyncStatusUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val getStatus = DefaultGetSyncStatusUseCase(Fixtures.syncJobs, Fixtures.clock)

        test("shows the sync scheduled at sign up and nothing for an unknown student") {
            val ana = Fixtures.signUp("ana@test.com")

            getStatus.execute(GetSyncStatusCommand(ana)).shouldNotBeNull().nextRunAt shouldBe Fixtures.now
            getStatus.execute(GetSyncStatusCommand(UserID.generate())) shouldBe null
        }
    }
}
