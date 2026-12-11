package br.com.mariofronza.sigabot.application.identity

import arrow.core.nonEmptyListOf
import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.assertRaised
import br.com.mariofronza.sigabot.application.identity.port.InstitutionRepository
import br.com.mariofronza.sigabot.application.identity.port.PasswordHasher
import br.com.mariofronza.sigabot.application.identity.port.SecretCipher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.succeeding
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.institution.Institution
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RegisterStudentTest : FunSpec({

    val users: UserRepository = mockk()
    val institutions: InstitutionRepository = mockk()
    val secretCipher: SecretCipher = mockk()
    val queue: SyncQueue = mockk(relaxed = true)
    val now = Instant.parse("2026-11-20T12:00:00Z")
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
    }
    val saved = slot<User>()
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hashed-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hashed-$rawPassword"
    }
    val registerStudent = RegisterStudent(users, institutions, hasher, secretCipher, queue, transaction, Clock.fixed(now, ZoneOffset.UTC))

    fun command(cpf: String = "00000000000") =
        RegisterStudent.Command(email = "Student@Test.com", password = "secret", cpf = cpf, sigaPassword = "siga")

    suspend fun register(cpf: String = "00000000000") = succeeding { registerStudent(command(cpf)) }

    beforeTest {
        coEvery { users.findByEmail(any()) } returns null
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, any()) } returns false
        coEvery { context(any<Raise<UserError>>()) { users.register(capture(saved)) } } answers { saved.captured }
        coEvery { institutions.findByCode(InstitutionCode.UDESC) } returns Institution(InstitutionCode.UDESC, "UDESC", 10.0)
        coEvery { secretCipher.encrypt(any()) } returns "encrypted"
        coEvery { secretCipher.digest(any()) } returns byteArrayOf(1)
    }

    test("registers a student with a hashed password and an encrypted SIGA account") {
        val student = register()

        student shouldBe saved.captured
        student.roles shouldBe setOf(Role.STUDENT)
        student.email.value shouldBe "student@test.com"
        student.passwordHash shouldBe "hashed-secret"
        student.academicAccounts.single().passwordCiphertext shouldBe "encrypted"
    }

    test("grants ADMIN at sign-up only to an email the operator listed") {
        val withAdmins = RegisterStudent(
            users, institutions, hasher, secretCipher, queue, transaction, Clock.fixed(now, ZoneOffset.UTC),
            adminEmails = setOf(Email.of("student@test.com")),
        )

        succeeding { withAdmins(RegisterStudent.Command("student@test.com", "secret", "00000000000", "siga")) }.roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
    }

    test("queues the first sync of a new student right away") {
        val student = register()

        coVerify { queue.enqueue(student.id, now) }
    }

    test("rejects an email that is already registered") {
        coEvery { users.findByEmail(any()) } returns saved.captured

        assertRaised { registerStudent(command()) } shouldBe EmailAlreadyRegistered
    }

    test("rejects a CPF that is already registered, whatever its formatting") {
        coEvery { secretCipher.digest("00000000000") } returns byteArrayOf(7)
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, byteArrayOf(7)) } returns true

        assertRaised { registerStudent(command(cpf = "000.000.000-00")) } shouldBe AcademicAccountAlreadyRegistered
    }

    test("lists every invalid field of the command at once") {
        val error = assertRaised { registerStudent(RegisterStudent.Command(email = "not-an-email", password = "", cpf = " ", sigaPassword = "")) }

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
