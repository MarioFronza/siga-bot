package br.com.mariofronza.sigabot.application.session.create

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class CreateSessionUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val issuer = SessionIssuer(Fixtures.sessions, Fixtures.accessTokens, Fixtures.clock)
        val createSession = DefaultCreateSessionUseCase(Fixtures.users, Fixtures.hasher, issuer)

        test("opens a session for the right password only") {
            val ana = Fixtures.signUp("ana@test.com", password = "secret")

            createSession.execute(CreateSessionCommand("ana@test.com", "secret")).success().userId shouldBe ana
            createSession.execute(CreateSessionCommand("ana@test.com", "wrong")).failure() shouldBe InvalidCredentials
        }
    }
}
