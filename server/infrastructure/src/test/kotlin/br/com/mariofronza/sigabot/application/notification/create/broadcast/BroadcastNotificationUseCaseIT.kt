package br.com.mariofronza.sigabot.application.notification.create.broadcast

import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.infrastructure.FakePush
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class BroadcastNotificationUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val push = FakePush()

        test("keeps the announcement for every active student and pushes it once") {
            val ana = Fixtures.signUp("ana@test.com")
            val bia = Fixtures.signUp("bia@test.com")

            DefaultBroadcastNotificationUseCase(Fixtures.notifications, push).execute(BroadcastNotificationCommand("As notas saíram")).success()

            listOf(ana, bia).forEach { Fixtures.notifications.findByRecipient(it, SearchQuery(0, 20)).items.single().message shouldBe "As notas saíram" }
            push.broadcasts shouldBe listOf("As notas saíram")
        }
    }
}
