package br.com.mariofronza.sigabot.infrastructure.api

import arrow.core.left
import arrow.core.nonEmptyListOf
import arrow.core.right
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationCommand
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentCommand
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentOutput
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsCommand
import br.com.mariofronza.sigabot.application.notification.retrieve.list.NotificationListOutput
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification as ValidationNotification
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import java.time.Instant
import java.util.UUID

class NotificationAPITest : ApiSpec({

    test("pages the notifications of the signed in user") {
        val user = signedIn(Role.STUDENT)
        val createdAt = Instant.parse("2026-11-20T12:00:00Z")
        coEvery { listNotifications.execute(ListNotificationsCommand(user.id, SearchQuery(1, 5))) } returns
            Pagination(1, 5, 6, listOf(NotificationListOutput(NotificationID(7), "Nova nota", NotificationKind.GRADE_POSTED, createdAt, AcademicPeriod(2026, 1))))

        api {
            val body = client.get("/api/v1/me/notifications?page=1&size=5") { bearer(user) }.json()

            body.at("content", 0, "id").text() shouldBe "7"
            body.at("content", 0, "message").text() shouldBe "Nova nota"
            body.at("content", 0, "kind").text() shouldBe "GRADE_POSTED"
            body.at("content", 0, "createdAt").text() shouldBe "2026-11-20T12:00:00Z"
            body.at("content", 0, "term", "year").text() shouldBe "2026"
            body.at("content", 0, "term", "term").text() shouldBe "1"
            body.at("page", "size").text() shouldBe "5"
            body.at("page", "number").text() shouldBe "1"
            body.at("page", "totalElements").text() shouldBe "6"
            body.at("page", "totalPages").text() shouldBe "2"
        }
    }

    test("pages 20 notifications by default and at most 100") {
        val user = signedIn(Role.STUDENT)
        coEvery { listNotifications.execute(any()) } answers { firstArg<ListNotificationsCommand>().query.let { Pagination(it.page, it.perPage, 0, emptyList()) } }

        api {
            client.get("/api/v1/me/notifications") { bearer(user) }
            client.get("/api/v1/me/notifications?page=-1&size=500") { bearer(user) }
        }

        coVerify { listNotifications.execute(ListNotificationsCommand(user.id, SearchQuery(0, 20))) }
        coVerify { listNotifications.execute(ListNotificationsCommand(user.id, SearchQuery(0, 100))) }
    }

    test("forbids students from broadcasting") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.post("/api/v1/notifications") { bearer(user); json("""{"message":"Oi"}""") }

            response.status shouldBe HttpStatusCode.Forbidden
            response.isProblem()
        }
    }

    test("lets admins broadcast") {
        val user = signedIn(Role.ADMIN)
        coEvery { broadcastNotification.execute(any()) } returns Unit.right()

        api {
            client.post("/api/v1/notifications") { bearer(user); json("""{"message":"Oi"}""") }.status shouldBe HttpStatusCode.Accepted
        }

        coVerify { broadcastNotification.execute(BroadcastNotificationCommand("Oi")) }
    }

    test("rejects a notification longer than 500 characters") {
        val user = signedIn(Role.ADMIN)
        coEvery { broadcastNotification.execute(any()) } returns
            InvalidInput(ValidationNotification(nonEmptyListOf(Error("message", "size must be between 0 and 500")))).left()

        api {
            val response = client.post("/api/v1/notifications") { bearer(user); json("""{"message":"${"a".repeat(501)}"}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.json().at("errors", 0, "field").text() shouldBe "message"
        }
    }

    test("lets admins notify one user") {
        val user = signedIn(Role.ADMIN)
        coEvery { notifyStudent.execute(NotifyStudentCommand(UserID(externalId), "Oi")) } returns NotifyStudentOutput(
            NotificationID(7), "Oi", NotificationKind.ANNOUNCEMENT, Instant.parse("2026-11-20T12:00:00Z"), user.id, user.fullName,
        ).right()

        api {
            val response = client.post("/api/v1/users/$externalId/notifications") { bearer(user); json("""{"message":"Oi"}""") }

            response.status shouldBe HttpStatusCode.Created
            val body = response.json()
            body.at("id").text() shouldBe "7"
            body.at("kind").text() shouldBe "ANNOUNCEMENT"
            body.at("recipient", "id").text() shouldBe externalId.toString()
            body.at("recipient", "fullName").text() shouldBe "Ana Souza"
        }
    }

    test("answers 404 when notifying an unknown user") {
        val user = signedIn(Role.ADMIN)
        val unknown = UserID.generate()
        coEvery { notifyStudent.execute(NotifyStudentCommand(unknown, "Oi")) } returns UserNotFound(unknown).left()

        api {
            val response = client.post("/api/v1/users/$unknown/notifications") { bearer(user); json("""{"message":"Oi"}""") }

            response.status shouldBe HttpStatusCode.NotFound
            response.isProblem()
        }
    }

    test("answers 400 for a user id that is not a UUID") {
        val user = signedIn(Role.ADMIN)

        api {
            client.post("/api/v1/users/not-a-uuid/notifications") { bearer(user); json("""{"message":"Oi"}""") }
                .status shouldBe HttpStatusCode.BadRequest
        }
    }
})
