package br.com.mariofronza.sigabot.application.user.retrieve.get

import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class GetUserByEmailUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("finds a registered user by email") {
            val ana = Fixtures.signUp("ana@test.com")
            val getUser = DefaultGetUserByEmailUseCase(Fixtures.users)

            getUser.execute("ana@test.com")?.id shouldBe ana
            getUser.execute("nobody@test.com") shouldBe null
        }
    }
}
