package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.application.sync.request.RequestSyncCommand
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusCommand
import br.com.mariofronza.sigabot.application.sync.retrieve.get.SyncStatusOutput
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.Role
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.serialization.json.JsonObject
import java.time.Instant

class SyncAPITest : ApiSpec({

    test("queues a sync of one term and points at the sync status") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.post("/api/v1/me/syncs") { bearer(user); json("""{"year":2026,"term":1}""") }

            response.status shouldBe HttpStatusCode.Accepted
            response.headers[HttpHeaders.Location] shouldBe "/api/v1/me/sync"
        }

        coVerify { requestSync.execute(RequestSyncCommand(user.id, SyncScope.Period(AcademicPeriod(2026, 1)))) }
    }

    test("queues a sync of every term") {
        val user = signedIn(Role.STUDENT)

        api {
            client.post("/api/v1/me/syncs") { bearer(user); json("""{"scope":"full"}""") }.status shouldBe HttpStatusCode.Accepted
        }

        coVerify { requestSync.execute(RequestSyncCommand(user.id, SyncScope.Everything)) }
    }

    test("asks for the term when syncing one term") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.post("/api/v1/me/syncs") { bearer(user); json("""{"year":2026}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
            response.json().at("detail").text() shouldBe "year and term are required to sync one term"
        }
    }

    test("shows the sync status of the signed in student") {
        val user = signedIn(Role.STUDENT)
        coEvery { getSyncStatus.execute(GetSyncStatusCommand(user.id)) } returns SyncStatusOutput(
            lastSyncedAt = Instant.parse("2026-11-20T12:00:00Z"),
            nextRunAt = Instant.parse("2026-11-20T13:00:00Z"),
            running = false,
            pending = true,
            attempts = 2,
            lastErrorReason = SyncFailureReason.INVALID_CREDENTIAL,
        )

        api {
            val body = client.get("/api/v1/me/sync") { bearer(user) }.json()

            body.at("lastSyncedAt").text() shouldBe "2026-11-20T12:00:00Z"
            body.at("nextRunAt").text() shouldBe "2026-11-20T13:00:00Z"
            body.at("running").text() shouldBe "false"
            body.at("pending").text() shouldBe "true"
            body.at("attempts").text() shouldBe "2"
            body.at("lastErrorReason").text() shouldBe "INVALID_CREDENTIAL"
            (body as JsonObject).containsKey("lastError") shouldBe false
        }
    }

    test("answers 404 when no sync is scheduled for the student") {
        val user = signedIn(Role.STUDENT)
        coEvery { getSyncStatus.execute(GetSyncStatusCommand(user.id)) } returns null

        api {
            client.get("/api/v1/me/sync") { bearer(user) }.status shouldBe HttpStatusCode.NotFound
        }
    }
})
