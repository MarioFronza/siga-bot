package br.com.mariofronza.sigabot.infrastructure.api

import arrow.core.left
import arrow.core.right
import br.com.mariofronza.sigabot.application.passwordreset.request.RequestPasswordResetCommand
import br.com.mariofronza.sigabot.application.passwordreset.reset.ResetPasswordCommand
import br.com.mariofronza.sigabot.domain.exceptions.ResetLinkExpired
import io.kotest.matchers.shouldBe
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.runs

class PasswordResetAPITest : ApiSpec({

    test("accepts a reset request without saying whether the email exists") {
        coEvery { requestPasswordReset.execute(any()) } just runs

        api {
            client.post("/api/v1/password-resets") { json("""{"email":"ana@test.com"}""") }.status shouldBe HttpStatusCode.Accepted
        }

        coVerify { requestPasswordReset.execute(RequestPasswordResetCommand("ana@test.com")) }
    }

    test("sets the new password from the token in the path") {
        coEvery { resetPassword.execute(any()) } returns Unit.right()

        api {
            client.put("/api/v1/password-resets/abc") { json("""{"password":"new-password"}""") }.status shouldBe HttpStatusCode.NoContent
        }

        coVerify { resetPassword.execute(ResetPasswordCommand("abc", "new-password")) }
    }

    test("answers 410 when the link expired or was used") {
        coEvery { resetPassword.execute(any()) } returns ResetLinkExpired.left()

        api {
            client.put("/api/v1/password-resets/abc") { json("""{"password":"new-password"}""") }.status shouldBe HttpStatusCode.Gone
        }
    }
})
