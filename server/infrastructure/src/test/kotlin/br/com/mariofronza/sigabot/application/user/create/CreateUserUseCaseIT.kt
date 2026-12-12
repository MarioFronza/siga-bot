package br.com.mariofronza.sigabot.application.user.create

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.infrastructure.Fixtures
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class CreateUserUseCaseIT : FunSpec() {

    init {
        extension(RollbackEachTest)

        val createUser = DefaultCreateUserUseCase(
            Fixtures.users, Fixtures.institutions, Fixtures.hasher, Fixtures.cipher, Fixtures.syncJobs, Fixtures.transaction, Fixtures.clock,
        )

        test("registers a student with an encrypted SIGA credential and queues the first sync") {
            val output = createUser.execute(CreateUserCommand("Ana@Test.com", "secret", "123.456.789-00", "siga")).success()

            val stored = Fixtures.users.findById(output.id).shouldNotBeNull()
            stored.email.value shouldBe "ana@test.com"
            stored.roles shouldBe setOf(Role.STUDENT)
            Fixtures.cipher.decrypt(stored.academicAccounts.single().passwordCiphertext) shouldBe "siga"
            Fixtures.syncJobs.statusOf(output.id, Fixtures.now).shouldNotBeNull().nextRunAt shouldBe Fixtures.now
        }

        test("refuses an email that is already registered") {
            createUser.execute(CreateUserCommand("ana@test.com", "secret", "11111111111", "siga")).success()

            createUser.execute(CreateUserCommand("ana@test.com", "secret", "22222222222", "siga")).failure() shouldBe EmailAlreadyRegistered
        }
    }
}
