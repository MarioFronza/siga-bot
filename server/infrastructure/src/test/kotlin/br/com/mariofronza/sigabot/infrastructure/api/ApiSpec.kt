package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsUseCase
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsUseCase
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationUseCase
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsUseCase
import br.com.mariofronza.sigabot.application.session.create.CreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionUseCase
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusUseCase
import br.com.mariofronza.sigabot.application.user.create.CreateUserUseCase
import br.com.mariofronza.sigabot.application.passwordreset.request.RequestPasswordResetUseCase
import br.com.mariofronza.sigabot.application.passwordreset.reset.ResetPasswordUseCase
import br.com.mariofronza.sigabot.application.user.delete.DeleteUserUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.GetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.list.ListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

abstract class ApiSpec(body: ApiSpec.() -> Unit) : FunSpec() {

    val jwt = JWTUtil("test-secret-test-secret-test-secret-0123")
    val getUserByEmail: GetUserByEmailUseCase = mockk()
    val createSession: CreateSessionUseCase = mockk()
    val refreshSession: RefreshSessionUseCase = mockk()
    val revokeSession: RevokeSessionUseCase = mockk(relaxed = true)
    val createUser: CreateUserUseCase = mockk()
    val listUsers: ListUsersUseCase = mockk()
    val updateCredential: UpdateCredentialUseCase = mockk()
    val deleteUser: DeleteUserUseCase = mockk()
    val requestPasswordReset: RequestPasswordResetUseCase = mockk()
    val resetPassword: ResetPasswordUseCase = mockk()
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
        deleteUser = deleteUser,
        requestPasswordReset = requestPasswordReset,
        resetPassword = resetPassword,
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

    init {
        beforeTest { clearAllMocks(answers = false) }
        body()
    }
}
