package br.com.mariofronza.sigabot.application.user.delete

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.WrongPassword
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class DeleteUserUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val issuer = SessionIssuer(Fixtures.sessions, Fixtures.accessTokens, Fixtures.clock)
        val deleteUser = DefaultDeleteUserUseCase(Fixtures.users, Fixtures.hasher)

        test("deletes the student with everything that belongs to them") {
            val ana = Fixtures.signUp("ana@test.com", password = "secret")
            val session = issuer.issue(Fixtures.users.findById(ana).shouldNotBeNull())
            Fixtures.notifications.create(ana, "Nova nota em Banco de Dados: 9,2", NotificationKind.GRADE_POSTED)

            deleteUser.execute(DeleteUserCommand(ana, "secret")).success()

            Fixtures.users.findById(ana).shouldBeNull()
            Fixtures.sessions.findByHash(RefreshToken.hash(session.refreshToken)).shouldBeNull()
            Fixtures.notifications.findByRecipient(ana, SearchQuery(0, 10)).total shouldBe 0L
            Fixtures.syncJobs.statusOf(ana, Fixtures.now).shouldBeNull()
        }

        test("keeps the student when the password is wrong") {
            val ana = Fixtures.signUp("ana@test.com", password = "secret")

            deleteUser.execute(DeleteUserCommand(ana, "wrong")).failure() shouldBe WrongPassword

            Fixtures.users.findById(ana).shouldNotBeNull()
        }
    }
}
