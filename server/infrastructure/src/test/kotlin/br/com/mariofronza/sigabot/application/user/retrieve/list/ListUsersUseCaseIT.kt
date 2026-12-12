package br.com.mariofronza.sigabot.application.user.retrieve.list

import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class ListUsersUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("lists the users whose email matches the terms") {
            Fixtures.signUp("ana@test.com")
            Fixtures.signUp("bia@test.com")

            val page = DefaultListUsersUseCase(Fixtures.users).execute(SearchQuery(0, 20, " ana@ "))

            page.total shouldBe 1
            page.items.single().email.value shouldBe "ana@test.com"
        }
    }
}
