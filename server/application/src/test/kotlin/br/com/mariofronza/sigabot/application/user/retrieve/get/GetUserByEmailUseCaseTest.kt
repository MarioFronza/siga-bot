package br.com.mariofronza.sigabot.application.user.retrieve.get

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class GetUserByEmailUseCaseTest : FunSpec({

    val ana = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    val users: UserGateway = mockk()
    coEvery { users.findByEmail(Email.of("ana@test.com")) } returns ana
    coEvery { users.findByEmail(Email.of("nobody@test.com")) } returns null
    val getUser = DefaultGetUserByEmailUseCase(users)

    test("finds a user by email") {
        getUser.execute("Ana@Test.com") shouldBe UserOutput.from(ana)
    }

    test("finds nobody for an unknown email") {
        getUser.execute("nobody@test.com") shouldBe null
    }

    test("finds nobody for a subject that is not an email") {
        getUser.execute("not-an-email") shouldBe null
    }
})
