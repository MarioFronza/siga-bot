package br.com.mariofronza.sigabot.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.resources.Resources
import io.ktor.client.plugins.resources.get
import io.ktor.client.plugins.resources.post
import io.ktor.client.plugins.resources.put
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/** The JSON settings the API speaks: unknown fields are ignored and absent optional fields read as null. */
val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** Where the client keeps the signed-in session. Each app stores it its own way. */
interface TokenStore {
    suspend fun load(): Session?
    suspend fun save(session: Session)
    suspend fun clear()
}

/** A request the API refused. [problem] is the RFC 9457 body when there is one. */
class ApiException(val status: Int, val problem: Problem?, val retryAfter: Duration? = null) :
    Exception(problem?.detail ?: "The API answered $status")

/**
 * The siga-bot API. [baseUrl] is the server origin, such as `https://siga.example.com`.
 *
 * Authenticated calls send the stored access token. On a `401` the client refreshes the session once and
 * retries. If the refresh fails, the stored session is cleared and the call throws [ApiException] with `401`.
 */
class SigaBotClient(baseUrl: String, private val tokens: TokenStore, engine: HttpClientEngine) {

    private val http = HttpClient(engine) {
        install(Resources)
        install(ContentNegotiation) { json(ApiJson) }
        defaultRequest {
            url(baseUrl)
            contentType(ContentType.Application.Json)
        }
    }

    private val refreshing = Mutex()

    suspend fun signUp(request: SignUpRequest): User = http.post(Api.Users()) { setBody(request) }.decode()

    suspend fun signIn(credentials: Credentials): Session =
        http.post(Api.Sessions()) { setBody(credentials) }.decode<Session>().also { tokens.save(it) }

    /** Revokes the session on the server and forgets it locally, even when the server cannot be reached. */
    suspend fun signOut() {
        val session = tokens.load() ?: return
        try {
            http.post(Api.Sessions.Revoke()) { setBody(RefreshRequest(session.refreshToken)) }.ensureSuccess()
        } finally {
            tokens.clear()
        }
    }

    suspend fun me(): User = authorized { auth -> http.get(Api.Me(), auth) }.decode()

    suspend fun terms(): List<Term> = authorized { auth -> http.get(Api.Me.Terms(), auth) }.decode()

    suspend fun enrollments(term: Term): List<Enrollment> =
        authorized { auth -> http.get(Api.Me.Terms.Enrollments(year = term.year, term = term.term), auth) }.decode()

    suspend fun requestSync(request: SyncRequest) =
        authorized { auth -> http.post(Api.Me.Syncs()) { auth(); setBody(request) } }.ensureSuccess()

    suspend fun syncStatus(): SyncStatus = authorized { auth -> http.get(Api.Me.Sync(), auth) }.decode()

    suspend fun updateSigaCredential(credential: SigaCredential) =
        authorized { auth -> http.put(Api.Me.SigaCredential()) { auth(); setBody(credential) } }.ensureSuccess()

    suspend fun notifications(page: Int = 0, size: Int? = null): Page<Notification> =
        authorized { auth -> http.get(Api.Me.Notifications(page = page, size = size), auth) }.decode()

    suspend fun searchUsers(query: String, page: Int = 0, size: Int? = null): Page<User> =
        authorized { auth -> http.get(Api.Users(query = query, page = page, size = size), auth) }.decode()

    suspend fun broadcast(request: NotificationRequest) =
        authorized { auth -> http.post(Api.Notifications()) { auth(); setBody(request) } }.ensureSuccess()

    suspend fun notify(userId: String, request: NotificationRequest): SentNotification =
        authorized { auth -> http.post(Api.Users.Notifications(id = userId)) { auth(); setBody(request) } }.decode()

    private suspend fun authorized(send: suspend (auth: HttpRequestBuilder.() -> Unit) -> HttpResponse): HttpResponse {
        val session = tokens.load() ?: throw ApiException(HttpStatusCode.Unauthorized.value, problem = null)
        val response = send { bearerAuth(session.accessToken) }
        if (response.status != HttpStatusCode.Unauthorized) return response
        val refreshed = refresh(session) ?: return response
        return send { bearerAuth(refreshed.accessToken) }
    }

    /**
     * Refresh tokens rotate, and reusing a spent one revokes the whole session. Concurrent calls therefore
     * refresh one at a time, and a call whose session another call already refreshed takes the new one.
     */
    private suspend fun refresh(stale: Session): Session? = refreshing.withLock {
        val current = tokens.load() ?: return null
        if (current.accessToken != stale.accessToken) return current
        val response = http.post(Api.Sessions.Refresh()) { setBody(RefreshRequest(current.refreshToken)) }
        if (!response.status.isSuccess()) {
            tokens.clear()
            return null
        }
        response.body<Session>().also { tokens.save(it) }
    }

    private suspend inline fun <reified T> HttpResponse.decode(): T {
        ensureSuccess()
        return body()
    }

    private suspend fun HttpResponse.ensureSuccess() {
        if (status.isSuccess()) return
        val problem = runCatching { ApiJson.decodeFromString<Problem>(bodyAsText()) }.getOrNull()
        val retryAfter = headers[HttpHeaders.RetryAfter]?.toLongOrNull()?.seconds
        throw ApiException(status.value, problem, retryAfter)
    }
}
