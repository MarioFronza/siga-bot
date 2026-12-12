package br.com.mariofronza.sigabot.application.user.retrieve.list

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class ListUsersUseCaseTest : FunSpec({

    test("searches with trimmed terms and lists the matches") {
        val ana = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
        val users: UserGateway = mockk()
        coEvery { users.search(SearchQuery(0, 20, "ana")) } returns Pagination(0, 20, 1, listOf(ana))

        DefaultListUsersUseCase(users).execute(SearchQuery(0, 20, "  ana ")) shouldBe
            Pagination(0, 20, 1, listOf(UserListOutput.from(ana)))
    }
})
