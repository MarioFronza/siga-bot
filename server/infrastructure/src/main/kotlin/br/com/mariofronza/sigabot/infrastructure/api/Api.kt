package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.NotificationRequest
import br.com.mariofronza.sigabot.api.RefreshRequest
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import br.com.mariofronza.sigabot.api.SyncRequest
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsUseCase
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsUseCase
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationCommand
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationUseCase
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentCommand
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsCommand
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsUseCase
import br.com.mariofronza.sigabot.application.session.create.CreateSessionCommand
import br.com.mariofronza.sigabot.application.session.create.CreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionCommand
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionCommand
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionUseCase
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncCommand
import br.com.mariofronza.sigabot.application.sync.request.RequestSyncUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusCommand
import br.com.mariofronza.sigabot.application.sync.retrieve.get.GetSyncStatusUseCase
import br.com.mariofronza.sigabot.application.user.create.CreateUserCommand
import br.com.mariofronza.sigabot.application.user.create.CreateUserUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.GetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.list.ListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialCommand
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.domain.validation.handler.Notification
import br.com.mariofronza.sigabot.infrastructure.api.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.api.security.clientAddress
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.http.content.staticResources
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.resources.Resources
import io.ktor.server.resources.get
import io.ktor.server.resources.post
import io.ktor.server.resources.put
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

class ApiDependencies(
    val jwt: JWTUtil,
    val getUserByEmail: GetUserByEmailUseCase,
    val createSession: CreateSessionUseCase,
    val refreshSession: RefreshSessionUseCase,
    val revokeSession: RevokeSessionUseCase,
    val createUser: CreateUserUseCase,
    val listUsers: ListUsersUseCase,
    val updateCredential: UpdateCredentialUseCase,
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

val ServerJson = Json(ApiJson) { explicitNulls = true }

private const val ACCESS = "access"
private val SigaLogin = RateLimitName("siga-login")
private const val DEFAULT_PAGE_SIZE = 20
private const val MAX_PAGE_SIZE = 100

class UserPrincipal(val user: UserOutput)

fun Application.api(deps: ApiDependencies) {
    install(ContentNegotiation) { json(ServerJson) }
    install(Resources)
    install(StatusPages) { problems() }
    install(MicrometerMetrics) { registry = deps.metrics }
    install(RateLimit) {
        register(SigaLogin) {
            rateLimiter(limit = deps.rateLimitPerMinute, refillPeriod = 1.minutes)
            requestKey { call ->
                val address = clientAddress(call.request.local.remoteAddress, call.request.headers[HttpHeaders.XForwardedFor])
                "$address ${call.request.path()}"
            }
        }
    }
    install(Authentication) {
        jwt(ACCESS) {
            verifier(deps.jwt.accessTokenVerifier)
            validate { credential ->
                credential.subject?.let { deps.getUserByEmail.execute(it) }?.let(::UserPrincipal)
            }
            challenge { _, _ -> call.respondProblem(HttpStatusCode.Unauthorized) }
        }
    }

    routing {
        operations(deps)
        identity(deps)
        academic(deps)
        notifications(deps)
        staticResources("/", "web") { default("index.html") }
        route("/api/{version}/{path...}") {
            handle {
                if (call.parameters["version"] == "v1") call.respondProblem(HttpStatusCode.NotFound)
                else call.respondProblem(HttpStatusCode.BadRequest, "Unsupported API version")
            }
        }
    }
}

private fun Route.operations(deps: ApiDependencies) {
    get("/health/live") { call.respondText("""{"status":"UP"}""", ContentType.Application.Json) }
    get("/health/ready") {
        val ready = withContext(Dispatchers.IO) { runCatching(deps.isReady).getOrDefault(false) }
        val status = if (ready) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable
        call.respondText("""{"status":"${if (ready) "UP" else "DOWN"}"}""", ContentType.Application.Json, status)
    }
    get("/metrics") { call.respondText(deps.metrics.scrape(), ContentType.parse("text/plain; version=0.0.4; charset=utf-8")) }
    get("/api/v1/openapi.json") {
        val document = checkNotNull(ApiDependencies::class.java.getResource("/openapi.json")) { "openapi.json is missing" }.readText()
        call.respondText(document, ContentType.Application.Json)
    }
}

private fun Route.identity(deps: ApiDependencies) {
    rateLimit(SigaLogin) {
        post<Api.Users> {
            val (email, password, credential) = call.receive<SignUpRequest>()
            answering {
                val user = deps.createUser.execute(CreateUserCommand(email, password, credential.cpf, credential.password))
                    .mapLeft(::signUpFields)
                    .bind()
                call.response.header(HttpHeaders.Location, "/api/v1/me")
                call.respond(HttpStatusCode.Created, user.toApi())
            }
        }
        post<Api.Sessions> {
            val (email, password) = call.receive<Credentials>()
            answering {
                val session = deps.createSession.execute(CreateSessionCommand(email, password)).bind()
                call.response.header(HttpHeaders.Authorization, "Bearer ${session.accessToken}")
                call.respond(session.toApi())
            }
        }
        post<Api.Sessions.Refresh> {
            val (refreshToken) = call.receive<RefreshRequest>()
            answering { call.respond(deps.refreshSession.execute(RefreshSessionCommand(refreshToken)).bind().toApi()) }
        }
    }
    post<Api.Sessions.Revoke> {
        val (refreshToken) = call.receive<RefreshRequest>()
        deps.revokeSession.execute(RevokeSessionCommand(refreshToken))
        call.respond(HttpStatusCode.NoContent)
    }
    authenticate(ACCESS) {
        get<Api.Me> { call.respond(call.user().toApi()) }
        get<Api.Users> { request ->
            call.user(Role.ADMIN)
            val query = request.query ?: throw badRequest("Required parameter 'query' is not present.")
            call.respond(deps.listUsers.execute(searchOf(request.page, request.size, query)).toApi { it.toApi() })
        }
    }
}

private fun Route.academic(deps: ApiDependencies) {
    authenticate(ACCESS) {
        get<Api.Me.Terms> {
            val student = call.user(Role.STUDENT)
            call.respond(deps.listEnrolledPeriods.execute(ListEnrolledPeriodsCommand(student.id)).map { it.toApi() })
        }
        get<Api.Me.Terms.Enrollments> { request ->
            val student = call.user(Role.STUDENT)
            val enrollments = deps.listEnrollments.execute(ListEnrollmentsCommand(student.id, request.year, request.term))
            call.respond(enrollments.map { it.toApi() })
        }
        get<Api.Me.Sync> {
            val student = call.user(Role.STUDENT)
            val status = deps.getSyncStatus.execute(GetSyncStatusCommand(student.id))
                ?: throw ProblemException(HttpStatusCode.NotFound, "No sync is scheduled for this student")
            call.respond(status.toApi())
        }
    }
    rateLimit(SigaLogin) {
        authenticate(ACCESS) {
            post<Api.Me.Syncs> {
                val student = call.user(Role.STUDENT)
                val scope = scopeOf(call.receive<SyncRequest>())
                deps.requestSync.execute(RequestSyncCommand(student.id, scope))
                call.response.header(HttpHeaders.Location, "/api/v1/me/sync")
                call.respond(HttpStatusCode.Accepted)
            }
            put<Api.Me.SigaCredential> {
                val student = call.user(Role.STUDENT)
                val (cpf, password) = call.receive<SigaCredential>()
                answering {
                    deps.updateCredential.execute(UpdateCredentialCommand(student.id, cpf, password)).bind()
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
    }
}

private fun Route.notifications(deps: ApiDependencies) {
    authenticate(ACCESS) {
        get<Api.Me.Notifications> { request ->
            val user = call.user()
            val page = deps.listNotifications.execute(ListNotificationsCommand(user.id, searchOf(request.page, request.size)))
            call.respond(page.toApi { it.toApi() })
        }
        post<Api.Notifications> {
            call.user(Role.ADMIN)
            val (message) = call.receive<NotificationRequest>()
            answering {
                deps.broadcastNotification.execute(BroadcastNotificationCommand(message)).bind()
                call.respond(HttpStatusCode.Accepted)
            }
        }
        post<Api.Users.Notifications> { request ->
            call.user(Role.ADMIN)
            val recipient = runCatching { UserID(UUID.fromString(request.id)) }.getOrElse { throw badRequest("Invalid user id ${request.id}") }
            val (message) = call.receive<NotificationRequest>()
            answering { call.respond(HttpStatusCode.Created, deps.notifyStudent.execute(NotifyStudentCommand(recipient, message)).bind().toApi()) }
        }
    }
}

private fun scopeOf(request: SyncRequest): SyncScope {
    if (request.scope == br.com.mariofronza.sigabot.api.SyncScope.FULL) return SyncScope.Everything
    val year = request.year
    val term = request.term
    if (year == null || term == null) throw badRequest("year and term are required to sync one term")
    return SyncScope.Period(AcademicPeriod(year, term))
}

private fun searchOf(page: Int?, size: Int?, terms: String = "") = SearchQuery(
    page = (page ?: 0).coerceAtLeast(0),
    perPage = size?.takeIf { it > 0 }?.coerceAtMost(MAX_PAGE_SIZE) ?: DEFAULT_PAGE_SIZE,
    terms = terms,
)

private val SIGN_UP_FIELDS = mapOf("cpf" to "sigaCredential.cpf", "sigaPassword" to "sigaCredential.password")

private fun signUpFields(error: DomainError): DomainError =
    if (error is InvalidInput) InvalidInput(Notification(error.notification.errors.map { it.copy(field = SIGN_UP_FIELDS[it.field] ?: it.field) })) else error

private fun ApplicationCall.user(role: Role? = null): UserOutput {
    val user = checkNotNull(principal<UserPrincipal>()) { "Route is not behind authentication" }.user
    if (role != null && role !in user.roles) throw ProblemException(HttpStatusCode.Forbidden)
    return user
}

