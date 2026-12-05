package br.com.mariofronza.sigabot.api

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Instant

/** The JSON below is copied from the README, which documents what the server answers. */
class ContractJsonTest : FunSpec({

    test("encodes a sign up") {
        val request = SignUpRequest("student@example.com", "app-password", SigaCredential("00000000000", "siga-password"))

        ApiJson.encodeToString(request) shouldBe
            """{"email":"student@example.com","password":"app-password","sigaCredential":{"cpf":"00000000000","password":"siga-password"}}"""
    }

    test("encodes a sync of one term") {
        ApiJson.encodeToString(SyncRequest.of(Term(2026, 1))) shouldBe """{"year":2026,"term":1}"""
    }

    test("encodes a sync of every term") {
        ApiJson.encodeToString(SyncRequest.everything()) shouldBe """{"scope":"full"}"""
    }

    test("decodes a user") {
        val json = """{ "id": "01a1f973-13ad-7a5c-80df-bf421ada5df1", "email": "student@example.com", "fullName": "", "roles": ["STUDENT"] }"""

        ApiJson.decodeFromString<User>(json) shouldBe
            User("01a1f973-13ad-7a5c-80df-bf421ada5df1", "student@example.com", "", setOf(Role.STUDENT))
    }

    test("decodes an enrollment still in progress") {
        val json = """{"subject":"Banco de Dados","classSection":"BAN01","courseLoad":72,"finalGrade":null,"absences":0,"attendancePercentage":null,"result":"Cursando"}"""

        ApiJson.decodeFromString<Enrollment>(json) shouldBe Enrollment("Banco de Dados", "BAN01", 72, null, 0, null, "Cursando")
    }

    test("decodes a sync status") {
        val json = """{"lastSyncedAt":"2026-11-20T12:00:00Z","nextRunAt":"2026-11-20T13:00:00Z","running":false,"pending":false,"attempts":1,"lastErrorReason":"SIGA_UNAVAILABLE"}"""

        ApiJson.decodeFromString<SyncStatus>(json) shouldBe SyncStatus(
            lastSyncedAt = Instant.parse("2026-11-20T12:00:00Z"),
            nextRunAt = Instant.parse("2026-11-20T13:00:00Z"),
            running = false,
            pending = false,
            attempts = 1,
            lastErrorReason = SyncFailureReason.SIGA_UNAVAILABLE,
        )
    }

    test("decodes a page of notifications") {
        val json = """{"content":[{"id":7,"message":"Ana, você possui uma nota nova da matéria Banco de Dados","kind":"GRADE_POSTED","createdAt":"2026-11-20T12:00:00Z"}],"page":{"size":20,"number":0,"totalElements":1,"totalPages":1}}"""

        ApiJson.decodeFromString<Page<Notification>>(json) shouldBe Page(
            listOf(Notification(7, "Ana, você possui uma nota nova da matéria Banco de Dados", NotificationKind.GRADE_POSTED, Instant.parse("2026-11-20T12:00:00Z"))),
            Page.Metadata(size = 20, number = 0, totalElements = 1, totalPages = 1),
        )
    }

    test("decodes a notification sent to one user") {
        val json = """{"id":8,"message":"Grades are out","kind":"ANNOUNCEMENT","createdAt":"2026-11-20T12:00:00Z","recipient":{"id":"01a1f973-13ad-7a5c-80df-bf421ada5df1","fullName":"Ana Souza"}}"""

        ApiJson.decodeFromString<SentNotification>(json).recipient shouldBe
            SentNotification.Recipient("01a1f973-13ad-7a5c-80df-bf421ada5df1", "Ana Souza")
    }
})
