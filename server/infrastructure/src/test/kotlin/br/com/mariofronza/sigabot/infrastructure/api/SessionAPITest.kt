package br.com.mariofronza.sigabot.infrastructure.api

import arrow.core.left
import arrow.core.right
import br.com.mariofronza.sigabot.application.session.create.CreateSessionCommand
import br.com.mariofronza.sigabot.application.session.create.CreateSessionOutput
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionCommand
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionOutput
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionCommand
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.user.Role
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify

class SessionAPITest : ApiSpec({

    test("opens a session with the app credentials") {
        val user = signedIn(Role.STUDENT)
        coEvery { createSession.execute(CreateSessionCommand("ana@test.com", "app-password")) } returns CreateSessionOutput("access", "refresh", user.id).right()

        api {
            val response = client.post("/api/v1/sessions") { json("""{"email":"ana@test.com","password":"app-password"}""") }

            response.status shouldBe HttpStatusCode.OK
            response.headers[HttpHeaders.Authorization] shouldBe "Bearer access"
            val body = response.json()
            body.at("accessToken").text() shouldBe "access"
            body.at("refreshToken").text() shouldBe "refresh"
            body.at("userId").text() shouldBe externalId.toString()
        }
    }

    test("refuses a session with a wrong password") {
        coEvery { createSession.execute(CreateSessionCommand("ana@test.com", "wrong")) } returns InvalidCredentials.left()

        api {
            val response = client.post("/api/v1/sessions") { json("""{"email":"ana@test.com","password":"wrong"}""") }

            response.status shouldBe HttpStatusCode.Unauthorized
            response.isProblem()
        }
    }

    test("refreshes a session from the refresh token in the body") {
        val user = signedIn(Role.STUDENT)
        coEvery { refreshSession.execute(RefreshSessionCommand("current")) } returns RefreshSessionOutput("new-access", "next", user.id).right()

        api {
            val response = client.post("/api/v1/sessions/refresh") { json("""{"refreshToken":"current"}""") }

            response.status shouldBe HttpStatusCode.OK
            response.json().at("accessToken").text() shouldBe "new-access"
            response.json().at("refreshToken").text() shouldBe "next"
        }
    }

    test("logs out by revoking the session of a refresh token") {
        api {
            client.post("/api/v1/sessions/revoke") { json("""{"refreshToken":"current"}""") }.status shouldBe HttpStatusCode.NoContent
        }

        coVerify { revokeSession.execute(RevokeSessionCommand("current")) }
    }

    test("answers 401 as a problem when the refresh token is rejected") {
        coEvery { refreshSession.execute(RefreshSessionCommand("invalid")) } returns InvalidRefreshToken("unknown token").left()

        api {
            val response = client.post("/api/v1/sessions/refresh") { json("""{"refreshToken":"invalid"}""") }

            response.status shouldBe HttpStatusCode.Unauthorized
            response.isProblem()
        }
    }

    test("answers 401 as a problem to a request without a token") {
        api {
            val response = client.get("/api/v1/me")

            response.status shouldBe HttpStatusCode.Unauthorized
            response.isProblem()
        }
    }

    test("answers 401 to an invalid token") {
        api {
            client.get("/api/v1/me") { header(HttpHeaders.Authorization, "Bearer invalid") }.status shouldBe HttpStatusCode.Unauthorized
        }
    }

    test("refuses a token for a user that no longer exists") {
        val user = signedIn(Role.STUDENT)
        coEvery { getUserByEmail.execute("ana@test.com") } returns null

        api {
            client.get("/api/v1/me") { bearer(user) }.status shouldBe HttpStatusCode.Unauthorized
        }
    }
})
