package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.TokenStore
import io.kotest.core.spec.Spec
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class MemoryPreferences : DevicePreferences {
    private val values = mutableMapOf<String, String>()
    override fun get(key: String): String? = values[key]
    override fun set(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}

class MemoryTokenStore(var session: Session? = null) : TokenStore {
    override suspend fun load() = session
    override suspend fun save(session: Session) {
        this.session = session
    }
    override suspend fun clear() {
        session = null
    }
}

val session = Session(accessToken = "access", refreshToken = "refresh", userId = "u1")

const val USER = """{"id":"u1","email":"ana@test.com","fullName":"","roles":["STUDENT"]}"""

fun client(tokens: TokenStore, handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
    SigaBotClient("https://siga.test", tokens, MockEngine(handler))

fun MockRequestHandleScope.json(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    vararg headers: Pair<String, String>,
): HttpResponseData = respond(
    body,
    status,
    headersOf(*(headers.map { it.first to listOf(it.second) } + (HttpHeaders.ContentType to listOf("application/json"))).toTypedArray()),
)

@OptIn(ExperimentalCoroutinesApi::class)
fun Spec.onTestMainDispatcher() {
    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }
}

@OptIn(ExperimentalCoroutinesApi::class)
fun onMain(block: suspend TestScope.() -> Unit) = runTest {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    try {
        block()
        advanceUntilIdle()
    } finally {
        Dispatchers.resetMain()
    }
}
