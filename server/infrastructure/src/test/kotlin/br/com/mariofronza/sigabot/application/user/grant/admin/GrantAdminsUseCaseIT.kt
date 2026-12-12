package br.com.mariofronza.sigabot.application.user.grant.admin

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class GrantAdminsUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        test("grants ADMIN to the listed users") {
            val ana = Fixtures.signUp("ana@test.com")

            DefaultGrantAdminsUseCase(Fixtures.users, setOf(Email.of("ana@test.com"))).execute() shouldBe GrantAdminsOutput(1)

            Fixtures.users.findById(ana).shouldNotBeNull().roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
        }
    }
}
