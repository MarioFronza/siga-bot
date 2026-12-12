package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.coVerify

class GrantAdminsTest : FunSpec({

    test("grants ADMIN to the listed users that exist and are not admins yet") {
        val ana = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
        val users: UserRepository = mockk(relaxed = true)
        coEvery { users.findByEmail(Email.of("ana@test.com")) } returns ana
        coEvery { users.findByEmail(Email.of("nobody@test.com")) } returns null

        GrantAdmins(users, setOf(Email.of("ana@test.com"), Email.of("nobody@test.com")))() shouldBe 1

        coVerify { users.save(ana.grant(Role.ADMIN)) }
    }
})
