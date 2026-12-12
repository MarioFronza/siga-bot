package br.com.mariofronza.sigabot.application.user.update.credential

import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class UpdateCredentialUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val update = DefaultUpdateCredentialUseCase(Fixtures.users, Fixtures.cipher, Fixtures.syncJobs, Fixtures.transaction, Fixtures.clock)

        test("stores the new SIGA credential encrypted") {
            val ana = Fixtures.signUp("ana@test.com", cpf = "11111111111")

            update.execute(UpdateCredentialCommand(ana, "22222222222", "new-password")).success()

            val account = Fixtures.users.findById(ana).shouldNotBeNull().academicAccounts.single()
            Fixtures.cipher.decrypt(account.loginCiphertext) shouldBe "22222222222"
            Fixtures.cipher.decrypt(account.passwordCiphertext) shouldBe "new-password"
        }
    }
}
