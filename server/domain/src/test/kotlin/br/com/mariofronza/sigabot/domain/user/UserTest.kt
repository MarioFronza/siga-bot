package br.com.mariofronza.sigabot.domain.user

import arrow.core.nonEmptyListOf
import br.com.mariofronza.sigabot.domain.assertRaised
import br.com.mariofronza.sigabot.domain.exceptions.NoAcademicAccount
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.succeeding
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class UserTest : FunSpec({

    val account = AcademicAccount(InstitutionCode.UDESC, "login", byteArrayOf(1), "password")

    fun student() = User.registerStudent(Email.of("ana@test.com"), "hash", account)

    test("registers a student with the student role and one academic account") {
        val user = student()

        user.roles shouldBe setOf(Role.STUDENT)
        user.isActive shouldBe true
        succeeding<NoAcademicAccount, AcademicAccount> { user.accountAt(InstitutionCode.UDESC) } shouldBe account
    }

    test("refuses to use an institution the user has no account at") {
        val user = student()

        assertRaised<NoAcademicAccount> { user.accountAt(InstitutionCode("ufpr")) } shouldBe NoAcademicAccount(user.id, InstitutionCode("ufpr"))
    }

    test("replaces the academic account of the same institution") {
        val new = AcademicAccount(InstitutionCode.UDESC, "new", byteArrayOf(2), "new-password")

        student().replaceAccount(new).academicAccounts shouldBe listOf(new)
    }

    test("keeps the full name SIGA reports and derives the first name") {
        val user = student().rename("Ana Souza")

        user.fullName shouldBe "Ana Souza"
        user.username shouldBe "Ana"
    }

    test("grants a role once") {
        student().grant(Role.ADMIN).grant(Role.ADMIN).roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
    }

    test("is the same user while its id is the same") {
        val user = student()

        user.rename("Ana Souza") shouldBe user
        student() shouldNotBe user
    }

    test("generates time-ordered user ids") {
        val first = UserID.generate()
        val second = UserID.generate()

        first.value.version() shouldBe 7
        first.value.variant() shouldBe 2
        first shouldNotBe second
        (first.value.mostSignificantBits ushr 16 <= second.value.mostSignificantBits ushr 16) shouldBe true
    }

    test("normalizes an email to lowercase without surrounding spaces") {
        Email.of("  Ana@Test.COM ").value shouldBe "ana@test.com"
    }

    test("rejects an email without an at sign") {
        shouldThrow<IllegalArgumentException> { Email.of("ana.test.com") }
    }

    test("parses a typed email into the field message the API shows") {
        succeeding<String, Email> { Email.parse("Ana@Test.com") }.value shouldBe "ana@test.com"
        assertRaised<String> { Email.parse(" ") } shouldBe "must not be blank"
        assertRaised<String> { Email.parse("ana.test.com") } shouldBe "must be a well-formed email address"
    }

    test("parses a typed cpf into the field message the API shows") {
        succeeding<String, Cpf> { Cpf.parse("123.456.789-00") }.value shouldBe "12345678900"
        assertRaised<String> { Cpf.parse("") } shouldBe "must not be blank"
        assertRaised<String> { Cpf.parse("abc") } shouldBe "must have digits"
    }

    test("keeps only the digits of a cpf") {
        Cpf.of("123.456.789-00").value shouldBe "12345678900"
    }

    test("validates every field of a sign up at once") {
        val notification = assertRaised<Notification> {
            Notification.validate(UserValidator("not-an-email", ""), AcademicAccountValidator(" ", "", passwordField = "sigaPassword"))
        }

        notification shouldBe Notification(
            nonEmptyListOf(
                Error("email", "must be a well-formed email address"),
                Error("password", "must not be blank"),
                Error("cpf", "must not be blank"),
                Error("sigaPassword", "must not be blank"),
            ),
        )
    }

    test("accepts a valid sign up") {
        succeeding<Notification, Unit> {
            Notification.validate(UserValidator("ana@test.com", "secret"), AcademicAccountValidator("123.456.789-00", "siga"))
        }
    }

    test("rejects a cpf without digits") {
        shouldThrow<IllegalArgumentException> { Cpf.of("abc") }
    }
})
