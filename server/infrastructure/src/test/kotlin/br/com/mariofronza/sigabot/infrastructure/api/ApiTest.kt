package br.com.mariofronza.sigabot.infrastructure.api

import arrow.core.left
import arrow.core.nonEmptyListOf
import arrow.core.right
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.EnrollmentListOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsUseCase
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.EnrolledPeriodOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsUseCase
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationCommand
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationUseCase
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentCommand
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentOutput
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsCommand
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.NotificationListOutput
import br.com.mariofronza.sigabot.application.session.create.CreateSessionCommand
import br.com.mariofronza.sigabot.application.session.create.CreateSessionOutput
import br.com.mariofronza.sigabot.application.session.create.CreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionCommand
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionOutput
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionCommand
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionUseCase
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncCommand
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusCommand
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.SyncStatusOutput
import br.com.mariofronza.sigabot.application.user.create.CreateUserOutput
import br.com.mariofronza.sigabot.application.user.create.CreateUserUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.GetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.list.ListUsersUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.list.UserListOutput
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialCommand
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialOutput
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification as ValidationNotification
import br.com.mariofronza.sigabot.infrastructure.api.security.JWTUtil
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.matchers.string.shouldStartWith
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.UUID

class ApiTest : FunSpec({

    val jwt = JWTUtil("test-secret-test-secret-test-secret-0123")
    val getUserByEmail: GetUserByEmailUseCase = mockk()
    val createSession: CreateSessionUseCase = mockk()
    val refreshSession: RefreshSessionUseCase = mockk()
    val revokeSession: RevokeSessionUseCase = mockk(relaxed = true)
    val createUser: CreateUserUseCase = mockk()
    val listUsers: ListUsersUseCase = mockk()
    val updateCredential: UpdateCredentialUseCase = mockk()
    val requestSync: RequestSyncUseCase = mockk(relaxed = true)
    val getSyncStatus: GetSyncStatusUseCase = mockk()
    val listEnrolledPeriods: ListEnrolledPeriodsUseCase = mockk()
    val listEnrollments: ListEnrollmentsUseCase = mockk()
    val listNotifications: ListNotificationsUseCase = mockk()
    val broadcastNotification: BroadcastNotificationUseCase = mockk()
    val notifyStudent: NotifyStudentUseCase = mockk()

    fun dependencies(ready: Boolean = true) = ApiDependencies(
        jwt = jwt,
        getUserByEmail = getUserByEmail,
        createSession = createSession,
        refreshSession = refreshSession,
        revokeSession = revokeSession,
        createUser = createUser,
        listUsers = listUsers,
        updateCredential = updateCredential,
        requestSync = requestSync,
        getSyncStatus = getSyncStatus,
        listEnrolledPeriods = listEnrolledPeriods,
        listEnrollments = listEnrollments,
        listNotifications = listNotifications,
        broadcastNotification = broadcastNotification,
        notifyStudent = notifyStudent,
        metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
        isReady = { ready },
        rateLimitPerMinute = 1000,
    )

    fun api(ready: Boolean = true, block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application { api(dependencies(ready)) }
        block()
    }

    val externalId = UUID.fromString("01a1f973-13ad-7a5c-80df-bf421ada5df1")

    fun signedIn(vararg roles: Role): User {
        val user = User(
            id = UserID(externalId),
            isActive = true,
            fullName = "Ana Souza",
            email = Email.of("ana@test.com"),
            passwordHash = "hash",
            roles = roles.toSet(),
            academicAccounts = emptyList(),
        )
        coEvery { getUserByEmail.execute("ana@test.com") } returns UserOutput.from(user)
        return user
    }

    fun HttpRequestBuilder.bearer(user: User) = header(HttpHeaders.Authorization, "Bearer ${jwt.generateAccessToken(user)}")

    fun HttpRequestBuilder.json(body: String) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    suspend fun HttpResponse.json(): JsonElement = Json.parseToJsonElement(bodyAsText())

    fun JsonElement.at(vararg path: Any): JsonElement = path.fold(this) { node, key ->
        when (key) {
            is Int -> node.jsonArray[key]
            else -> node.jsonObject.getValue(key.toString())
        }
    }

    fun JsonElement.text() = jsonPrimitive.content

    fun HttpResponse.isProblem() = contentType()?.withoutParameters() shouldBe ContentType("application", "problem+json")

    fun enrollment(user: User) = Enrollment(
        studentId = user.id,
        offering = SubjectOffering(InstitutionCode.UDESC, AcademicPeriod(2026, 1), "ESO", "ESO-1", "Banco de Dados", courseLoad = 72),
        grade = Grade(8.5),
        absences = 2,
        attendance = Attendance(95.0),
        result = "Aprovado",
    )

    val signUp = """{"email":"ana@test.com","password":"app-password","sigaCredential":{"cpf":"000","password":"siga"}}"""

    beforeTest { clearAllMocks(answers = false) }

    test("signs a student up and points at the profile") {
        coEvery { createUser.execute(any()) } returns CreateUserOutput(UserID(externalId), Email.of("ana@test.com"), "", setOf(Role.STUDENT)).right()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Created
            response.headers[HttpHeaders.Location] shouldBe "/api/v1/me"
            response.json().at("id").text() shouldBe externalId.toString()
            response.json().at("roles") shouldBe JsonArray(listOf(JsonPrimitive("STUDENT")))
        }
    }

    test("rejects an invalid sign up as a problem") {
        coEvery { createUser.execute(any()) } returns InvalidInput(
            ValidationNotification(
                nonEmptyListOf(
                    Error("email", "must be a well-formed email address"),
                    Error("password", "must not be blank"),
                    Error("cpf", "must not be blank"),
                ),
            ),
        ).left()

        api {
            val response = client.post("/api/v1/users") {
                json("""{"email":"not-an-email","password":"","sigaCredential":{"cpf":"","password":"siga"}}""")
            }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
            val body = response.json()
            body.at("detail").text() shouldBe "Invalid request content."
            body.at("instance").text() shouldBe "/api/v1/users"
            body.at("errors").jsonArray.map { it.at("field").text() } shouldContainExactlyInAnyOrder listOf("email", "password", "sigaCredential.cpf")
            body.at("errors", 0, "message").text().shouldNotBeEmpty()
        }
    }

    test("rejects a body it cannot read as a problem") {
        api {
            val response = client.post("/api/v1/users") { json("""{"email":"ana@test.com"}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
        }
    }

    test("answers 409 when the email is already registered") {
        coEvery { createUser.execute(any()) } returns EmailAlreadyRegistered.left()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Conflict
            response.isProblem()
            val body = response.json()
            body.at("type").text() shouldBe "urn:siga-bot:problem:email-already-registered"
            body.at("title").text() shouldBe "Conflict"
            body.at("detail").text() shouldBe "User already exists"
            body.at("field").text() shouldBe "email"
        }
    }

    test("answers 409 on the cpf field when the SIGA credential is already registered") {
        coEvery { createUser.execute(any()) } returns AcademicAccountAlreadyRegistered.left()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Conflict
            response.json().at("type").text() shouldBe "urn:siga-bot:problem:siga-credential-already-registered"
            response.json().at("field").text() shouldBe "cpf"
        }
    }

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

    test("shows the signed in user") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.get("/api/v1/me") { bearer(user) }

            response.status shouldBe HttpStatusCode.OK
            val body = response.json()
            body.at("id").text() shouldBe externalId.toString()
            body.at("email").text() shouldBe "ana@test.com"
            body.at("fullName").text() shouldBe "Ana Souza"
        }
    }

    test("shows the roles of the signed in user") {
        val user = signedIn(Role.STUDENT, Role.ADMIN)

        api {
            client.get("/api/v1/me") { bearer(user) }.json().at("roles").jsonArray.map { it.text() } shouldContainExactlyInAnyOrder listOf("STUDENT", "ADMIN")
        }
    }

    test("rejects an unsupported api version") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.get("/api/v2/me") { bearer(user) }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
        }
    }

    test("answers 404 as a problem for an unknown route") {
        api {
            val response = client.get("/api/v1/nothing-here")

            response.status shouldBe HttpStatusCode.NotFound
            response.isProblem()
        }
    }

    test("lists the terms the student is enrolled in") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrolledPeriods.execute(ListEnrolledPeriodsCommand(user.id)) } returns listOf(EnrolledPeriodOutput(2026, 2), EnrolledPeriodOutput(2026, 1))

        api {
            val body = client.get("/api/v1/me/terms") { bearer(user) }.json()

            body.at(0, "year").text() shouldBe "2026"
            body.at(0, "term").text() shouldBe "2"
            body.at(1, "term").text() shouldBe "1"
        }
    }

    test("forbids an admin without the student role from reading grades") {
        val user = signedIn(Role.ADMIN)

        api {
            client.get("/api/v1/me/terms") { bearer(user) }.status shouldBe HttpStatusCode.Forbidden
        }
    }

    test("lists the enrollments of a term") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrollments.execute(ListEnrollmentsCommand(user.id, 2026, 1)) } returns listOf(EnrollmentListOutput.from(enrollment(user)))

        api {
            val first = client.get("/api/v1/me/terms/2026/1/enrollments") { bearer(user) }.json().at(0)

            first.at("subject").text() shouldBe "Banco de Dados"
            first.at("classSection").text() shouldBe "ESO-1"
            first.at("courseLoad").text() shouldBe "72"
            first.at("finalGrade").text() shouldBe "8.5"
            first.at("absences").text() shouldBe "2"
            first.at("attendancePercentage").text() shouldBe "95.0"
            first.at("result").text() shouldBe "Aprovado"
        }
    }

    test("writes the grades SIGA has no value for as null") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrollments.execute(ListEnrollmentsCommand(user.id, 2026, 1)) } returns listOf(EnrollmentListOutput.from(enrollment(user).copy(grade = null, attendance = null)))

        api {
            val first = client.get("/api/v1/me/terms/2026/1/enrollments") { bearer(user) }.json().at(0).jsonObject

            first["finalGrade"] shouldBe JsonNull
            first["attendancePercentage"] shouldBe JsonNull
        }
    }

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

    test("updates the SIGA credential of the signed in student") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns UpdateCredentialOutput(user.id).right()

        api {
            client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":"111.111.111-11","password":"new"}""") }
                .status shouldBe HttpStatusCode.NoContent
        }

        coVerify { updateCredential.execute(UpdateCredentialCommand(user.id, "111.111.111-11", "new")) }
    }

    test("rejects a blank SIGA credential") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns InvalidInput(ValidationNotification(nonEmptyListOf(Error("cpf", "must not be blank")))).left()

        api {
            val response = client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":" ","password":"new"}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.json().at("errors", 0, "field").text() shouldBe "cpf"
        }
    }

    test("answers 409 on the cpf field when the new SIGA credential belongs to someone else") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns AcademicAccountAlreadyRegistered.left()

        api {
            val response = client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":"222","password":"new"}""") }

            response.status shouldBe HttpStatusCode.Conflict
            response.json().at("field").text() shouldBe "cpf"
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

    test("pages the notifications of the signed in user") {
        val user = signedIn(Role.STUDENT)
        val createdAt = Instant.parse("2026-11-20T12:00:00Z")
        coEvery { listNotifications.execute(ListNotificationsCommand(user.id, SearchQuery(1, 5))) } returns
            Pagination(1, 5, 6, listOf(NotificationListOutput(NotificationID(7), "Nova nota", NotificationKind.GRADE_POSTED, createdAt)))

        api {
            val body = client.get("/api/v1/me/notifications?page=1&size=5") { bearer(user) }.json()

            body.at("content", 0, "id").text() shouldBe "7"
            body.at("content", 0, "message").text() shouldBe "Nova nota"
            body.at("content", 0, "kind").text() shouldBe "GRADE_POSTED"
            body.at("content", 0, "createdAt").text() shouldBe "2026-11-20T12:00:00Z"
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

    test("lets admins search users a page at a time") {
        val admin = signedIn(Role.ADMIN)
        coEvery { listUsers.execute(SearchQuery(0, 20, "ana")) } returns Pagination(0, 20, 1, listOf(UserListOutput.from(admin)))

        api {
            val body = client.get("/api/v1/users?query=ana") { bearer(admin) }.json()

            body.at("content", 0, "id").text() shouldBe externalId.toString()
            body.at("content", 0, "fullName").text() shouldBe "Ana Souza"
            body.at("page", "totalElements").text() shouldBe "1"
        }
    }

    test("asks for the query when searching users") {
        val admin = signedIn(Role.ADMIN)

        api {
            client.get("/api/v1/users") { bearer(admin) }.status shouldBe HttpStatusCode.BadRequest
        }
    }

    test("forbids students from searching users") {
        val user = signedIn(Role.STUDENT)

        api {
            client.get("/api/v1/users?query=ana") { bearer(user) }.status shouldBe HttpStatusCode.Forbidden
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

    test("reports liveness and readiness") {
        api(ready = true) {
            client.get("/health/live").status shouldBe HttpStatusCode.OK
            client.get("/health/ready").status shouldBe HttpStatusCode.OK
        }
        api(ready = false) {
            client.get("/health/ready").status shouldBe HttpStatusCode.ServiceUnavailable
        }
    }

    test("serves Prometheus metrics") {
        api {
            val response = client.get("/metrics")

            response.status shouldBe HttpStatusCode.OK
            response.bodyAsText() shouldStartWith "#"
        }
    }
})
