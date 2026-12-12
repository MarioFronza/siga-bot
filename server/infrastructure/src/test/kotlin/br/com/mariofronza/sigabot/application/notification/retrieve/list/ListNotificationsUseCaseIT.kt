package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class ListNotificationsUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("pages the notifications of a student") {
            val ana = Fixtures.signUp("ana@test.com")
            listOf("primeira", "segunda", "terceira").forEach { Fixtures.notifications.create(ana, it, NotificationKind.ANNOUNCEMENT) }

            val page = DefaultListNotificationsUseCase(Fixtures.notifications).execute(ListNotificationsCommand(ana, SearchQuery(0, 2)))

            page.total shouldBe 3
            page.items.size shouldBe 2
        }
    }
}
