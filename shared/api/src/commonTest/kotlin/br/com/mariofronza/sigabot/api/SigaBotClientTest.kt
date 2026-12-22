package br.com.mariofronza.sigabot.api

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class SigaBotClientTest : FunSpec({

    val user = """{"id":"01a1f973-13ad-7a5c-80df-bf421ada5df1","email":"ana@test.com","fullName":"Ana","roles":["STUDENT"]}"""
    val stale = Session(accessToken = "old-access", refreshToken = "old-refresh", userId = "u1")
    val fresh = Session(accessToken = "new-access", refreshToken = "new-refresh", userId = "u1")

    fun client(tokens: TokenStore, handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        SigaBotClient("https://siga.test", tokens, MockEngine(handler))

    test("refreshes an expired session once and retries with the new token") {
        val tokens = MemoryTokenStore(stale)
        val refreshBodies = mutableListOf<String>()
        val api = client(tokens) { request ->
            when (request.url.encodedPath) {
                "/api/v1/sessions/refresh" -> {
                    refreshBodies += request.body.toByteArray().decodeToString()
                    json(ApiJson.encodeToString(fresh))
                }
                "/api/v1/me" -> when (request.headers[HttpHeaders.Authorization]) {
                    "Bearer new-access" -> json(user)
                    else -> json("""{"status":401}""", HttpStatusCode.Unauthorized)
                }
                else -> error("Unexpected ${request.url}")
            }
        }

        api.me().email shouldBe "ana@test.com"
        refreshBodies shouldBe listOf("""{"refreshToken":"old-refresh"}""")
        tokens.session shouldBe fresh
    }

    test("forgets the session when the refresh is refused") {
        val tokens = MemoryTokenStore(stale)
        val api = client(tokens) { json("""{"status":401}""", HttpStatusCode.Unauthorized) }

        shouldThrow<ApiException> { api.me() }.status shouldBe 401
        tokens.session.shouldBeNull()
    }

    test("refreshes once when several calls find the session expired, since a spent refresh token revokes it") {
        val tokens = MemoryTokenStore(stale)
        var refreshes = 0
        val api = client(tokens) { request ->
            when (request.url.encodedPath) {
                "/api/v1/sessions/refresh" -> {
                    refreshes++
                    json(ApiJson.encodeToString(fresh))
                }
                else -> when (request.headers[HttpHeaders.Authorization]) {
                    "Bearer new-access" -> json("[]")
                    else -> json("""{"status":401}""", HttpStatusCode.Unauthorized)
                }
            }
        }

        coroutineScope { List(5) { async { api.terms() } }.awaitAll() }

        refreshes shouldBe 1
    }

    test("reads the field of a conflict") {
        val api = client(MemoryTokenStore(null)) {
            json(
                """{"type":"urn:siga-bot:problem:email-already-registered","status":409,"title":"Conflict","detail":"User already exists","instance":"/api/v1/users","field":"email"}""",
                HttpStatusCode.Conflict,
            )
        }

        val problem = shouldThrow<ApiException> { api.signUp(SignUpRequest("a@b.com", "pw", SigaCredential("1", "pw"))) }.problem

        problem?.type shouldBe "urn:siga-bot:problem:email-already-registered"
        problem?.field shouldBe "email"
    }

    test("lists every invalid field of a bad request") {
        val api = client(MemoryTokenStore(null)) {
            json(
                """{"status":400,"title":"Bad Request","detail":"Invalid request content.","instance":"/api/v1/users","errors":[{"field":"email","message":"must be a well-formed email address"},{"field":"sigaCredential.cpf","message":"must not be blank"}]}""",
                HttpStatusCode.BadRequest,
            )
        }

        val problem = shouldThrow<ApiException> { api.signUp(SignUpRequest("", "pw", SigaCredential("", "pw"))) }.problem

        problem?.errors?.map { it.field } shouldBe listOf("email", "sigaCredential.cpf")
    }

    test("tells when a rate-limited client may retry") {
        val api = client(MemoryTokenStore(null)) {
            respond(
                """{"status":429,"title":"Too Many Requests"}""",
                HttpStatusCode.TooManyRequests,
                headersOf(HttpHeaders.ContentType to listOf("application/problem+json"), HttpHeaders.RetryAfter to listOf("30")),
            )
        }

        shouldThrow<ApiException> { api.signIn(Credentials("a@b.com", "pw")) }.retryAfter shouldBe 30.seconds
    }

    test("keeps the session after signing in") {
        val tokens = MemoryTokenStore(null)
        val api = client(tokens) { json(ApiJson.encodeToString(fresh)) }

        api.signIn(Credentials("a@b.com", "pw"))

        tokens.session shouldBe fresh
    }

    test("forgets the session on sign out even when the server cannot revoke it") {
        val tokens = MemoryTokenStore(fresh)
        val api = client(tokens) { json("""{"status":500}""", HttpStatusCode.InternalServerError) }

        shouldThrow<ApiException> { api.signOut() }
        tokens.session.shouldBeNull()
    }

    test("forgets the session once the account is deleted") {
        val tokens = MemoryTokenStore(fresh)
        val api = client(tokens) { request ->
            request.method shouldBe HttpMethod.Delete
            request.url.encodedPath shouldBe "/api/v1/me"
            json("", HttpStatusCode.NoContent)
        }

        api.deleteMe("secret")

        tokens.session.shouldBeNull()
    }

    test("keeps the session when the password does not delete the account") {
        val tokens = MemoryTokenStore(fresh)
        val api = client(tokens) { json("""{"status":403,"errors":[{"field":"password","message":"Wrong password"}]}""", HttpStatusCode.Forbidden) }

        shouldThrow<ApiException> { api.deleteMe("wrong") }.status shouldBe 403
        tokens.session shouldBe fresh
    }
})

private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

private class MemoryTokenStore(var session: Session?) : TokenStore {
    override suspend fun load() = session
    override suspend fun save(session: Session) {
        this.session = session
    }

    override suspend fun clear() {
        session = null
    }
}
