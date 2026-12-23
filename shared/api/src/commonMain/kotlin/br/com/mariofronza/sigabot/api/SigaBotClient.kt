package br.com.mariofronza.sigabot.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.resources.Resources
import io.ktor.client.plugins.resources.delete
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
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

interface TokenStore {
    suspend fun load(): Session?
    suspend fun save(session: Session)
    suspend fun clear()
}

class ApiException(val status: Int, val problem: Problem?, val retryAfter: Duration? = null) :
    Exception(problem?.detail ?: "The API answered $status")

class SigaBotClient(baseUrl: String, private val tokens: TokenStore, engine: HttpClientEngine) {

    private val http = HttpClient(engine) {
        install(Resources)
        install(ContentNegotiation) { json(ApiJson) }
        defaultRequest {
            url(baseUrl)
            contentType(ContentType.Application.Json)
        }
        HttpResponseValidator {
            handleResponseExceptionWithRequest { cause, _ -> if (cause !is Exception) throw IOException(cause.message, cause) }
        }
    }

    private val refreshing = Mutex()

    suspend fun signUp(request: SignUpRequest): User = http.post(Api.Users()) { setBody(request) }.decode()

    suspend fun signIn(credentials: Credentials): Session =
        http.post(Api.Sessions()) { setBody(credentials) }.decode<Session>().also { tokens.save(it) }

    suspend fun signOut() {
        val session = tokens.load() ?: return
        try {
            http.post(Api.Sessions.Revoke()) { setBody(RefreshRequest(session.refreshToken)) }.ensureSuccess()
        } finally {
            tokens.clear()
        }
    }

    suspend fun requestPasswordReset(email: String) {
        http.post(Api.PasswordResets()) { setBody(PasswordResetRequest(email)) }.ensureSuccess()
    }

    suspend fun resetPassword(token: String, password: String) {
        http.put(Api.PasswordResets.Token(token = token)) { setBody(NewPasswordRequest(password)) }.ensureSuccess()
        tokens.clear()
    }

    suspend fun me(): User = authorized { auth -> http.get(Api.Me(), auth) }.decode()

    suspend fun deleteMe(password: String) {
        authorized { auth -> http.delete(Api.Me()) { auth(); setBody(DeleteAccountRequest(password)) } }.ensureSuccess()
        tokens.clear()
    }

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
