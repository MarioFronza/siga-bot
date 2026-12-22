package br.com.mariofronza.sigabot.e2e.user

import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.Role
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import br.com.mariofronza.sigabot.e2e.E2ESpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.Tags
import io.kotest.matchers.shouldBe

@Tags("E2ETest")
class UserE2ETest : E2ESpec({

    test("signs a student up, signs in and shows the profile") {
        e2e {
            val ana = sigaBot()
            val email = unique("ana")

            val user = ana.signedUp(email)

            ana.me() shouldBe user
            user.roles shouldBe setOf(Role.STUDENT)
        }
    }

    test("refuses a second sign up with the same email") {
        e2e {
            val email = unique("ana")
            sigaBot().signedUp(email)

            shouldThrow<ApiException> { sigaBot().signUp(SignUpRequest(email, "app-password", SigaCredential("98765432100", "siga"))) }
                .status shouldBe 409
        }
    }

    test("deletes the account and signs every device out") {
        e2e {
            val email = unique("ana")
            val phone = sigaBot().apply { signedUp(email) }
            val laptop = sigaBot().apply { signIn(Credentials(email, "app-password")) }

            phone.deleteMe("app-password")

            shouldThrow<ApiException> { phone.me() }.status shouldBe 401
            shouldThrow<ApiException> { laptop.me() }.status shouldBe 401
            shouldThrow<ApiException> { sigaBot().signIn(Credentials(email, "app-password")) }.status shouldBe 401
        }
    }

    test("keeps the account when the password is wrong") {
        e2e {
            val ana = sigaBot()
            val user = ana.signedUp(unique("ana"))

            val refused = shouldThrow<ApiException> { ana.deleteMe("not-my-password") }

            refused.status shouldBe 403
            refused.problem?.errors?.map { it.field } shouldBe listOf("password")
            ana.me() shouldBe user
        }
    }

    test("grants ADMIN at sign up to an email the operator listed") {
        e2e {
            sigaBot().signedUp(adminEmail).roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
        }
    }
})
