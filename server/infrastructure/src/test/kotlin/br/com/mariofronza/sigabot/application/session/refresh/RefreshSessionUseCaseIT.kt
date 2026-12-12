package br.com.mariofronza.sigabot.application.session.refresh

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

@Tags("IntegrationTest")
class RefreshSessionUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val issuer = SessionIssuer(Fixtures.sessions, Fixtures.accessTokens, Fixtures.clock)
        val refresh = DefaultRefreshSessionUseCase(Fixtures.sessions, Fixtures.users, issuer, Fixtures.transaction, Fixtures.clock)

        test("rotates the refresh token and refuses the old one") {
            val ana = Fixtures.users.findById(Fixtures.signUp("ana@test.com")).shouldNotBeNull()
            val first = issuer.issue(ana)

            refresh.execute(RefreshSessionCommand(first.refreshToken)).success().userId shouldBe ana.id
            refresh.execute(RefreshSessionCommand(first.refreshToken)).failure().shouldBeInstanceOf<InvalidRefreshToken>()
        }
    }
}
