package br.com.mariofronza.sigabot.application.user.create

import arrow.core.nonEmptyListOf
import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.institution.Institution
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.institution.InstitutionGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerifyOrder
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class CreateUserUseCaseTest : FunSpec({

    val users: UserGateway = mockk()
    val institutions: InstitutionGateway = mockk()
    val secretCipher: CredentialCipher = mockk()
    val queue: SyncJobGateway = mockk(relaxed = true)
    val now = Instant.parse("2026-11-20T12:00:00Z")
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
    }
    val saved = slot<User>()
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hashed-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hashed-$rawPassword"
    }
    val createUser = DefaultCreateUserUseCase(users, institutions, hasher, secretCipher, queue, transaction, Clock.fixed(now, ZoneOffset.UTC))

    fun command(cpf: String = "00000000000") =
        CreateUserCommand(email = "Student@Test.com", password = "secret", cpf = cpf, sigaPassword = "siga")

    suspend fun register(cpf: String = "00000000000") = createUser.execute(command(cpf)).success()

    beforeTest {
        coEvery { users.findByEmail(any()) } returns null
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, any()) } returns false
        coEvery { context(any<Raise<UserError>>()) { users.register(capture(saved)) } } answers { saved.captured }
        coEvery { institutions.findByCode(InstitutionCode.UDESC) } returns Institution(InstitutionCode.UDESC, "UDESC", 10.0)
        coEvery { secretCipher.encrypt(any()) } returns "encrypted"
        coEvery { secretCipher.digest(any()) } returns byteArrayOf(1)
    }

    test("registers a student with a hashed password and an encrypted SIGA account") {
        val output = register()

        output shouldBe CreateUserOutput.from(saved.captured)
        output.roles shouldBe setOf(Role.STUDENT)
        output.email.value shouldBe "student@test.com"
        saved.captured.passwordHash shouldBe "hashed-secret"
        saved.captured.academicAccounts.single().passwordCiphertext shouldBe "encrypted"
    }

    test("grants ADMIN at sign-up only to an email the operator listed") {
        val withAdmins = DefaultCreateUserUseCase(
            users, institutions, hasher, secretCipher, queue, transaction, Clock.fixed(now, ZoneOffset.UTC),
            adminEmails = setOf(Email.of("student@test.com")),
        )

        withAdmins.execute(CreateUserCommand("student@test.com", "secret", "00000000000", "siga")).success().roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
    }

    test("queues the first sync of a new student right away, over every term") {
        val student = register()

        coVerifyOrder {
            queue.enqueue(student.id, now)
            queue.request(student.id, SyncScope.Everything, now)
        }
    }

    test("rejects an email that is already registered") {
        coEvery { users.findByEmail(any()) } returns saved.captured

        createUser.execute(command()).failure() shouldBe EmailAlreadyRegistered
    }

    test("rejects a CPF that is already registered, whatever its formatting") {
        coEvery { secretCipher.digest("00000000000") } returns byteArrayOf(7)
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, byteArrayOf(7)) } returns true

        createUser.execute(command(cpf = "000.000.000-00")).failure() shouldBe AcademicAccountAlreadyRegistered
    }

    test("lists every invalid field of the command at once") {
        val error = createUser.execute(CreateUserCommand(email = "not-an-email", password = "", cpf = " ", sigaPassword = "")).failure()

        error shouldBe InvalidInput(
            Notification(
                nonEmptyListOf(
                    Error("email", "must be a well-formed email address"),
                    Error("password", "must not be blank"),
                    Error("cpf", "must not be blank"),
                    Error("sigaPassword", "must not be blank"),
                ),
            ),
        )
    }
})
