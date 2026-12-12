package br.com.mariofronza.sigabot.application.notification.create.direct

import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class NotifyStudentUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("keeps the notification and queues its push") {
            val ana = Fixtures.signUp("ana@test.com")

            val output = DefaultNotifyStudentUseCase(Fixtures.users, Fixtures.notifications, Fixtures.outbox, Fixtures.transaction)
                .execute(NotifyStudentCommand(ana, "Oi")).success()

            Fixtures.notifications.findByRecipient(ana, SearchQuery(0, 20)).items.single().id shouldBe output.id
            Fixtures.outbox.countPending(10) shouldBe 1
        }
    }
}
