package br.com.mariofronza.sigabot.application.user.delete

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.WrongPassword
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs

class DeleteUserUseCaseTest : FunSpec({

    val user = User.registerStudent(Email.of("ana@test.com"), "hash-of-secret", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hash-of-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hash-of-$rawPassword"
    }

    fun users(): UserGateway = mockk {
        coEvery { findById(user.id) } returns user
        coEvery { findById(neq(user.id)) } returns null
        coEvery { delete(any()) } just runs
    }

    test("deletes the account when the password matches") {
        val users = users()

        DefaultDeleteUserUseCase(users, hasher).execute(DeleteUserCommand(user.id, "secret")).success()

        coVerify(exactly = 1) { users.delete(user.id) }
    }

    test("keeps the account when the password is wrong") {
        val users = users()

        DefaultDeleteUserUseCase(users, hasher).execute(DeleteUserCommand(user.id, "wrong")).failure() shouldBe WrongPassword

        coVerify(exactly = 0) { users.delete(any()) }
    }

    test("says the account is gone when it is unknown") {
        val unknown = UserID.generate()

        DefaultDeleteUserUseCase(users(), hasher).execute(DeleteUserCommand(unknown, "secret")).failure() shouldBe UserNotFound(unknown)
    }
})
