package br.com.mariofronza.sigabot.application.session.revoke

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.session.refresh.DefaultRefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionCommand
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.types.shouldBeInstanceOf

@Tags("IntegrationTest")
class RevokeSessionUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val issuer = SessionIssuer(Fixtures.sessions, Fixtures.accessTokens, Fixtures.clock)
        val refresh = DefaultRefreshSessionUseCase(Fixtures.sessions, Fixtures.users, issuer, Fixtures.transaction, Fixtures.clock)

        test("revokes the session of a refresh token") {
            val session = issuer.issue(Fixtures.users.findById(Fixtures.signUp("ana@test.com")).shouldNotBeNull())

            DefaultRevokeSessionUseCase(Fixtures.sessions, Fixtures.clock).execute(RevokeSessionCommand(session.refreshToken))

            refresh.execute(RefreshSessionCommand(session.refreshToken)).failure().shouldBeInstanceOf<InvalidRefreshToken>()
        }
    }
}
