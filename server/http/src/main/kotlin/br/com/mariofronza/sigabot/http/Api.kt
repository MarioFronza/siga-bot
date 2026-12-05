package br.com.mariofronza.sigabot.http

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.NotificationRequest
import br.com.mariofronza.sigabot.api.RefreshRequest
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import br.com.mariofronza.sigabot.api.SyncRequest
import br.com.mariofronza.sigabot.entity.term.AcademicPeriod
import br.com.mariofronza.sigabot.entity.user.Email
import br.com.mariofronza.sigabot.entity.user.Role
import br.com.mariofronza.sigabot.entity.user.User
import br.com.mariofronza.sigabot.entity.user.UserId
import br.com.mariofronza.sigabot.http.security.JWTUtil
import br.com.mariofronza.sigabot.http.security.clientAddress
import br.com.mariofronza.sigabot.usecases.academic.ListEnrolledPeriods
import br.com.mariofronza.sigabot.usecases.academic.ListPeriodEnrollments
import br.com.mariofronza.sigabot.usecases.academic.RequestSync
import br.com.mariofronza.sigabot.usecases.academic.ShowSyncStatus
import br.com.mariofronza.sigabot.usecases.academic.port.SyncScope
import br.com.mariofronza.sigabot.usecases.identity.RefreshSession
import br.com.mariofronza.sigabot.usecases.identity.RegisterStudent
import br.com.mariofronza.sigabot.usecases.identity.RevokeSession
import br.com.mariofronza.sigabot.usecases.identity.SearchUsers
import br.com.mariofronza.sigabot.usecases.identity.SignIn
import br.com.mariofronza.sigabot.usecases.identity.UpdateSigaCredential
import br.com.mariofronza.sigabot.usecases.identity.port.UserRepository
import br.com.mariofronza.sigabot.usecases.notification.BroadcastNotification
import br.com.mariofronza.sigabot.usecases.notification.ListNotifications
import br.com.mariofronza.sigabot.usecases.notification.NotifyStudent
import br.com.mariofronza.sigabot.usecases.shared.PageRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.set
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.forwardedheaders.XForwardedHeaders
import io.ktor.server.plugins.origin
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
    val users: UserRepository,
    val jwt: JWTUtil,
    val signIn: SignIn,
    val refreshSession: RefreshSession,
    val revokeSession: RevokeSession,
    val registerStudent: RegisterStudent,
    val searchUsers: SearchUsers,
    val updateSigaCredential: UpdateSigaCredential,
    val requestSync: RequestSync,
    val showSyncStatus: ShowSyncStatus,
    val listEnrolledPeriods: ListEnrolledPeriods,
    val listPeriodEnrollments: ListPeriodEnrollments,
    val listNotifications: ListNotifications,
    val broadcastNotification: BroadcastNotification,
    val notifyStudent: NotifyStudent,
    val metrics: PrometheusMeterRegistry,
    val isReady: () -> Boolean,
    val rateLimitPerMinute: Int = 10,
)

/** Like [ApiJson], but writes absent values as `null`, as the API always has. */
val ServerJson = Json(ApiJson) { explicitNulls = true }

private const val ACCESS = "access"
private val SigaLogin = RateLimitName("siga-login")
private const val DEFAULT_PAGE_SIZE = 20
private const val MAX_PAGE_SIZE = 100
private const val MAX_MESSAGE_LENGTH = 500

class UserPrincipal(val user: User)

fun Application.api(deps: ApiDependencies) {
    install(XForwardedHeaders)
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
                val email = credential.subject?.let { runCatching { Email.of(it) }.getOrNull() }
                email?.let { io { deps.users.findByEmail(it) } }?.let(::UserPrincipal)
            }
            challenge { _, _ -> call.respondProblem(HttpStatusCode.Unauthorized) }
        }
    }

    routing {
        operations(deps)
        identity(deps)
        academic(deps)
        notifications(deps)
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
        val ready = io { runCatching(deps.isReady).getOrDefault(false) }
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
            val request = call.receive<SignUpRequest>()
            validate {
                notBlank(request.email, "email")
                check(request.email.isBlank() || EMAIL.matches(request.email), "email", "must be a well-formed email address")
                notBlank(request.password, "password")
                notBlank(request.sigaCredential.cpf, "sigaCredential.cpf")
                notBlank(request.sigaCredential.password, "sigaCredential.password")
            }
            val (email, password, credential) = request
            val user = io { deps.registerStudent(RegisterStudent.Command(email, password, credential.cpf, credential.password)) }
            call.response.header(HttpHeaders.Location, call.absolute("/api/v1/me"))
            call.respond(HttpStatusCode.Created, user.toApi())
        }
        post<Api.Sessions> {
            val (email, password) = call.receive<Credentials>()
            val session = io { deps.signIn(email, password) }
            call.response.header(HttpHeaders.Authorization, "Bearer ${session.accessToken}")
            call.respond(session.toApi())
        }
        post<Api.Sessions.Refresh> {
            val (refreshToken) = call.receive<RefreshRequest>()
            call.respond(io { deps.refreshSession(refreshToken) }.toApi())
        }
    }
    post<Api.Sessions.Revoke> {
        val (refreshToken) = call.receive<RefreshRequest>()
        io { deps.revokeSession(refreshToken) }
        call.respond(HttpStatusCode.NoContent)
    }
    authenticate(ACCESS) {
        get<Api.Me> { call.respond(call.user().toApi()) }
        get<Api.Users> { request ->
            call.user(Role.ADMIN)
            val query = request.query ?: throw badRequest("Required parameter 'query' is not present.")
            val page = pageOf(request.page, request.size)
            call.respond(io { deps.searchUsers(query, page) }.toApi { it.toApi() })
        }
    }
}

private fun Route.academic(deps: ApiDependencies) {
    authenticate(ACCESS) {
        get<Api.Me.Terms> {
            val student = call.user(Role.STUDENT)
            call.respond(io { deps.listEnrolledPeriods(student.id) }.map { it.toApi() })
        }
        get<Api.Me.Terms.Enrollments> { request ->
            val student = call.user(Role.STUDENT)
            val enrollments = io { deps.listPeriodEnrollments(student.id, AcademicPeriod(request.year, request.term)) }
            call.respond(enrollments.map { it.toApi() })
        }
        get<Api.Me.Sync> {
            val student = call.user(Role.STUDENT)
            val status = io { deps.showSyncStatus(student.id) }
                ?: throw ProblemException(HttpStatusCode.NotFound, "No sync is scheduled for this student")
            call.respond(status.toApi())
        }
    }
    rateLimit(SigaLogin) {
        authenticate(ACCESS) {
            post<Api.Me.Syncs> {
                val student = call.user(Role.STUDENT)
                val scope = scopeOf(call.receive<SyncRequest>())
                io { deps.requestSync(student.id, scope) }
                call.response.header(HttpHeaders.Location, call.absolute("/api/v1/me/sync"))
                call.respond(HttpStatusCode.Accepted)
            }
            put<Api.Me.SigaCredential> {
                val student = call.user(Role.STUDENT)
                val (cpf, password) = call.receive<SigaCredential>()
                validate {
                    notBlank(cpf, "cpf")
                    notBlank(password, "password")
                }
                io { deps.updateSigaCredential(student, UpdateSigaCredential.Command(cpf, password)) }
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private fun Route.notifications(deps: ApiDependencies) {
    authenticate(ACCESS) {
        get<Api.Me.Notifications> { request ->
            val user = call.user()
            val page = io { deps.listNotifications(user.id, pageOf(request.page, request.size)) }
            call.respond(page.toApi { it.toApi() })
        }
        post<Api.Notifications> {
            call.user(Role.ADMIN)
            val message = call.receiveMessage()
            io { deps.broadcastNotification(message) }
            call.respond(HttpStatusCode.Accepted)
        }
        post<Api.Users.Notifications> { request ->
            call.user(Role.ADMIN)
            val recipient = runCatching { UserId(UUID.fromString(request.id)) }.getOrElse { throw badRequest("Invalid user id ${request.id}") }
            val message = call.receiveMessage()
            call.respond(HttpStatusCode.Created, io { deps.notifyStudent(recipient, message) }.toApi())
        }
    }
}

private suspend fun ApplicationCall.receiveMessage(): String {
    val (message) = receive<NotificationRequest>()
    validate {
        notBlank(message, "message")
        check(message.length <= MAX_MESSAGE_LENGTH, "message", "size must be between 0 and $MAX_MESSAGE_LENGTH")
    }
    return message
}

private fun scopeOf(request: SyncRequest): SyncScope {
    if (request.scope == br.com.mariofronza.sigabot.api.SyncScope.FULL) return SyncScope.Everything
    val year = request.year
    val term = request.term
    if (year == null || term == null) throw badRequest("year and term are required to sync one term")
    return SyncScope.Period(AcademicPeriod(year, term))
}

/** Pages the way the Spring API did: page 0 and 20 items by default, at most [MAX_PAGE_SIZE] items. */
private fun pageOf(page: Int?, size: Int?) = PageRequest(
    number = (page ?: 0).coerceAtLeast(0),
    size = size?.takeIf { it > 0 }?.coerceAtMost(MAX_PAGE_SIZE) ?: DEFAULT_PAGE_SIZE,
)

private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+$")

private fun ApplicationCall.user(role: Role? = null): User {
    val user = checkNotNull(principal<UserPrincipal>()) { "Route is not behind authentication" }.user
    if (role != null && role !in user.roles) throw ProblemException(HttpStatusCode.Forbidden)
    return user
}

private fun ApplicationCall.absolute(path: String): String {
    val origin = request.origin
    return URLBuilder(
        protocol = URLProtocol.createOrDefault(origin.scheme),
        host = origin.serverHost,
        port = origin.serverPort,
    ).apply { set(path = path) }.buildString()
}

/** Use cases still block on JDBC and SIGA, so they run off the request threads. */
private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }
