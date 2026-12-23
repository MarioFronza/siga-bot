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
import br.com.mariofronza.sigabot.application.user.retrieve.list.ListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialUseCase
import br.com.mariofronza.sigabot.infrastructure.api.controllers.EnrollmentController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.NotificationController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.OperationsController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.PasswordResetController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.SessionController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.SyncController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.UserController
import br.com.mariofronza.sigabot.infrastructure.api.controllers.globalExceptionHandler
import br.com.mariofronza.sigabot.infrastructure.api.controllers.respondProblem
import br.com.mariofronza.sigabot.infrastructure.configuration.ServerJson
import br.com.mariofronza.sigabot.infrastructure.configuration.configureSecurity
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.http.HttpHeaders
import io.ktor.server.response.header
import io.ktor.server.http.content.staticResources
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.resources.Resources
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry

class ApiDependencies(
    val jwt: JWTUtil,
    val getUserByEmail: GetUserByEmailUseCase,
    val createSession: CreateSessionUseCase,
    val refreshSession: RefreshSessionUseCase,
    val revokeSession: RevokeSessionUseCase,
    val createUser: CreateUserUseCase,
    val listUsers: ListUsersUseCase,
    val updateCredential: UpdateCredentialUseCase,
    val deleteUser: DeleteUserUseCase,
    val requestPasswordReset: RequestPasswordResetUseCase,
    val resetPassword: ResetPasswordUseCase,
    val requestSync: RequestSyncUseCase,
    val getSyncStatus: GetSyncStatusUseCase,
    val listEnrolledPeriods: ListEnrolledPeriodsUseCase,
    val listEnrollments: ListEnrollmentsUseCase,
    val listNotifications: ListNotificationsUseCase,
    val broadcastNotification: BroadcastNotificationUseCase,
    val notifyStudent: NotifyStudentUseCase,
    val metrics: PrometheusMeterRegistry,
    val isReady: () -> Boolean,
    val rateLimitPerMinute: Int = 10,
)

fun Application.api(deps: ApiDependencies) {
    install(ContentNegotiation) { json(ServerJson) }
    install(Resources)
    install(StatusPages) { globalExceptionHandler() }
    install(MicrometerMetrics) { registry = deps.metrics }
    configureSecurity(deps.jwt, deps.getUserByEmail, deps.rateLimitPerMinute)

    routing {
        operationsApi(OperationsController(deps.metrics, deps.isReady))
        userApi(UserController(deps.createUser, deps.listUsers, deps.updateCredential, deps.deleteUser))
        sessionApi(SessionController(deps.createSession, deps.refreshSession, deps.revokeSession))
        passwordResetApi(PasswordResetController(deps.requestPasswordReset, deps.resetPassword))
        enrollmentApi(EnrollmentController(deps.listEnrolledPeriods, deps.listEnrollments))
        syncApi(SyncController(deps.requestSync, deps.getSyncStatus))
        notificationApi(NotificationController(deps.listNotifications, deps.broadcastNotification, deps.notifyStudent))
        staticResources("/", "web") {
            default("index.html")
            modify { resource, call -> call.response.header(HttpHeaders.CacheControl, cacheControlOf(resource.path)) }
        }
        route("/api/{version}/{path...}") {
            handle {
                if (call.parameters["version"] == "v1") call.respondProblem(HttpStatusCode.NotFound)
                else call.respondProblem(HttpStatusCode.BadRequest, "Unsupported API version")
            }
        }
    }
}

private val contentHashed = Regex("""/[0-9a-f]{20}\.wasm$""")

private fun cacheControlOf(path: String): String =
    if (contentHashed.containsMatchIn(path)) "public, max-age=31536000, immutable" else "no-cache"
