package br.com.mariofronza.sigabot.e2e.passwordreset

import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.e2e.E2ESpec
import br.com.mariofronza.sigabot.e2e.MemoryTokens
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.Tags
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("E2ETest")
class PasswordResetE2ETest : E2ESpec({

    test("sets a new password from the emailed token and signs every device out") {
        e2e {
            val email = unique("ana")
            val tokens = MemoryTokens()
            sigaBot(tokens).signedUp(email, password = "old-password")
            val signedIn = tokens.load().shouldNotBeNull()

            sigaBot().requestPasswordReset(email)
            sigaBot().resetPassword(mail.tokenFor(email), "new-password")

            sigaBot().signIn(Credentials(email, "new-password")).userId shouldBe signedIn.userId
            shouldThrow<ApiException> { sigaBot().signIn(Credentials(email, "old-password")) }.status shouldBe 401
            shouldThrow<ApiException> { sigaBot(MemoryTokens(signedIn.copy(accessToken = "rejected"))).me() }.status shouldBe 401
        }
    }

    test("answers the same for an unknown email and sends nothing") {
        e2e {
            val sent = mail.sent.size

            sigaBot().requestPasswordReset(unique("nobody"))

            mail.sent.size shouldBe sent
        }
    }

    test("refuses a token that was already used") {
        e2e {
            val email = unique("ana")
            sigaBot().signedUp(email)
            sigaBot().requestPasswordReset(email)
            val token = mail.tokenFor(email)
            sigaBot().resetPassword(token, "new-password")

            shouldThrow<ApiException> { sigaBot().resetPassword(token, "another-password") }.status shouldBe 410
        }
    }
})
