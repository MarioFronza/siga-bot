package br.com.mariofronza.sigabot.application.session.create

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.Session
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class CreateSessionUseCaseTest : FunSpec({

    val user = User.registerStudent(Email.of("ana@test.com"), "hash-of-secret", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    val users: UserGateway = mockk()
    coEvery { users.findByEmail(Email.of("ana@test.com")) } returns user
    coEvery { users.findByEmail(Email.of("nobody@test.com")) } returns null
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hash-of-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hash-of-$rawPassword"
    }
    val issuer: SessionIssuer = mockk()
    coEvery { issuer.issue(user) } returns Session("access", "refresh", user.id)
    val createSession = DefaultCreateSessionUseCase(users, hasher, issuer)

    test("opens a session when the password matches") {
        createSession.execute(CreateSessionCommand("ana@test.com", "secret")).success() shouldBe CreateSessionOutput("access", "refresh", user.id)
    }

    test("refuses a wrong password") {
        createSession.execute(CreateSessionCommand("ana@test.com", "wrong")).failure() shouldBe InvalidCredentials
    }

    test("refuses an unknown email") {
        createSession.execute(CreateSessionCommand("nobody@test.com", "secret")).failure() shouldBe InvalidCredentials
    }

    test("refuses an email that is not an email") {
        createSession.execute(CreateSessionCommand("not-an-email", "secret")).failure() shouldBe InvalidCredentials
    }
})
