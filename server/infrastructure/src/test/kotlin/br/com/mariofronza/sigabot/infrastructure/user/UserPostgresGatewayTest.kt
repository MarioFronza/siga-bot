package br.com.mariofronza.sigabot.infrastructure.user

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.INSTITUTIONS
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class UserPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val dsl = TestDatabase.dsl
    private val udesc = InstitutionCode.UDESC
    private val ufpr = InstitutionCode("ufpr")

    private suspend fun seedUfpr() = jdbc {
        dsl.insertInto(INSTITUTIONS)
            .set(INSTITUTIONS.CODE, ufpr.value)
            .set(INSTITUTIONS.NAME, "Universidade Federal do Paraná")
            .set(INSTITUTIONS.GRADE_SCALE_MAX, 100.toBigDecimal())
            .execute()
    }

    private suspend fun newUser(
        digest: ByteArray = byteArrayOf(1, 2, 3),
        email: String = "student@test.com",
        institution: InstitutionCode = udesc,
    ) = users.save(User.registerStudent(Email.of(email), "hash", AcademicAccount(institution, "login", digest, "password")))

    init {
        extension(RollbackEachTest)

        test("keeps the id the domain gave the user") {
            val saved = newUser()

            users.findById(saved.id).shouldNotBeNull().id shouldBe saved.id
        }

        test("raises a conflict when another user registered the email") {
            newUser(email = "ana@test.com")
            val twin = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(udesc, "login", byteArrayOf(9), "password"))

            recover({ users.register(twin) }) { it } shouldBe EmailAlreadyRegistered
        }

        test("raises a conflict when another user registered the SIGA login") {
            newUser(digest = byteArrayOf(4), email = "ana@test.com")
            val twin = User.registerStudent(Email.of("bia@test.com"), "hash", AcademicAccount(udesc, "login", byteArrayOf(4), "password"))

            recover({ users.register(twin) }) { it } shouldBe AcademicAccountAlreadyRegistered
        }

        test("loads a user with roles and academic accounts") {
            val saved = newUser(digest = byteArrayOf(4, 5, 6))

            val loaded = users.findByEmail(Email.of("student@test.com")).shouldNotBeNull()

            loaded.id shouldBe saved.id
            loaded.roles shouldBe setOf(Role.STUDENT)
            loaded.academicAccounts.single().loginDigest shouldBe byteArrayOf(4, 5, 6)
            loaded.academicAccounts.single().loginCiphertext shouldBe "login"
            loaded.academicAccounts.single().institution shouldBe udesc
        }

        test("updates an existing user") {
            val saved = newUser()
            users.save(saved.rename("Ana Souza").copy(isActive = false))

            val loaded = users.findById(saved.id).shouldNotBeNull()
            loaded.fullName shouldBe "Ana Souza"
            loaded.isActive shouldBe false
        }

        test("updates the academic account of an existing user") {
            val saved = newUser(digest = byteArrayOf(1))
            users.save(saved.replaceAccount(AcademicAccount(udesc, "new-login", byteArrayOf(2), "new-password")))

            val account = users.findById(saved.id).shouldNotBeNull().academicAccounts.single()
            account.loginCiphertext shouldBe "new-login"
            account.loginDigest shouldBe byteArrayOf(2)
            account.passwordCiphertext shouldBe "new-password"
        }

        test("lists only active users") {
            val active = newUser()
            users.save(newUser(digest = byteArrayOf(7), email = "gone@test.com").copy(isActive = false))

            users.findAllActive().map { it.id } shouldBe listOf(active.id)
        }

        test("searches users by part of the email or name, ignoring case, a page at a time") {
            users.save(newUser(digest = byteArrayOf(1), email = "ana@test.com").rename("Ana Souza"))
            users.save(newUser(digest = byteArrayOf(2), email = "bia@test.com").rename("Beatriz Anaya"))
            users.save(newUser(digest = byteArrayOf(3), email = "caio@test.com").rename("Caio Lima"))

            val page = users.search(SearchQuery(0, 1, "ANA"))

            page.items.map { it.fullName } shouldBe listOf("Ana Souza")
            page.total shouldBe 2
            users.search(SearchQuery(0, 10, "caio@")).items.map { it.fullName } shouldBe listOf("Caio Lima")
            users.search(SearchQuery(0, 10, "100%")).total shouldBe 0
        }

        test("finds an academic account by its login digest within the institution") {
            newUser(digest = byteArrayOf(9, 9, 9))

            users.existsByLoginDigest(udesc, byteArrayOf(9, 9, 9)) shouldBe true
        }

        test("accepts the same login in another institution") {
            seedUfpr()
            newUser(digest = byteArrayOf(9, 9, 9))
            newUser(digest = byteArrayOf(9, 9, 9), email = "other@test.com", institution = ufpr)

            users.existsByLoginDigest(ufpr, byteArrayOf(9, 9, 9)) shouldBe true
        }
    }
}
