package br.com.mariofronza.sigabot.application.notification.deliver

import br.com.mariofronza.sigabot.infrastructure.FakePush
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock

@Tags("IntegrationTest")
class DeliverOutboxUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val push = FakePush()

        test("pushes the queued messages and empties the outbox") {
            val ana = Fixtures.signUp("ana@test.com")
            Fixtures.outbox.add(ana, "Nova nota")

            DefaultDeliverOutboxUseCase(Fixtures.outbox, push, Clock.systemUTC()).execute() shouldBe DeliverOutboxOutput(1)

            push.direct shouldBe listOf(ana to "Nova nota")
            Fixtures.outbox.countPending(DefaultDeliverOutboxUseCase.MAX_ATTEMPTS) shouldBe 0
        }
    }
}
