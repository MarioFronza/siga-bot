package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.application.assertRaised
import br.com.mariofronza.sigabot.application.identity.port.PasswordHasher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.succeeding
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class SignInTest : FunSpec({

    val user = User.registerStudent(Email.of("ana@test.com"), "hash-of-secret", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    val users: UserRepository = mockk()
    coEvery { users.findByEmail(Email.of("ana@test.com")) } returns user
    coEvery { users.findByEmail(Email.of("nobody@test.com")) } returns null
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hash-of-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hash-of-$rawPassword"
    }
    val openSession: OpenSession = mockk()
    coEvery { openSession(user) } returns Session("access", "refresh", user.id)
    val signIn = SignIn(users, hasher, openSession)

    test("opens a session when the password matches") {
        succeeding { signIn("ana@test.com", "secret") } shouldBe Session("access", "refresh", user.id)
    }

    test("refuses a wrong password") {
        assertRaised { signIn("ana@test.com", "wrong") } shouldBe InvalidCredentials
    }

    test("refuses an unknown email") {
        assertRaised { signIn("nobody@test.com", "secret") } shouldBe InvalidCredentials
    }

    test("refuses an email that is not an email") {
        assertRaised { signIn("not-an-email", "secret") } shouldBe InvalidCredentials
    }
})
