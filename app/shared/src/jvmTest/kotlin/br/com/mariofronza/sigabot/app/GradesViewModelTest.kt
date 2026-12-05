package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.SyncFailureReason
import br.com.mariofronza.sigabot.api.Term
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val TERMS = """[{"year":2025,"term":2},{"year":2026,"term":1},{"year":2025,"term":1}]"""
private const val SYNCED = """{"lastSyncedAt":"2026-11-20T12:00:00Z","nextRunAt":"2026-11-20T13:00:00Z","running":false,"pending":false,"attempts":0,"lastErrorReason":null}"""
private const val NEVER_SYNCED = """{"lastSyncedAt":null,"nextRunAt":"2026-11-20T13:00:00Z","running":false,"pending":false,"attempts":0,"lastErrorReason":null}"""

private fun enrollments(subject: String) =
    """[{"subject":"$subject","classSection":"BAN01","courseLoad":72,"finalGrade":8.5,"absences":2,"attendancePercentage":null,"result":"Aprovado"}]"""

private fun status(pending: Boolean = false, running: Boolean = false, reason: SyncFailureReason? = null, syncedAt: String = "2026-11-20T12:00:00Z") =
    """{"lastSyncedAt":"$syncedAt","nextRunAt":"2026-11-20T13:00:00Z","running":$running,"pending":$pending,"attempts":1,"lastErrorReason":${reason?.let { "\"$it\"" } ?: "null"}}"""

private class Server(var terms: String = TERMS, val statuses: ArrayDeque<String> = ArrayDeque(listOf(SYNCED))) {
    val calls = mutableListOf<String>()
    val syncBodies = mutableListOf<String>()

    fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val path = request.url.encodedPath
        calls += "${request.method.value} $path"
        return when {
            path == "/api/v1/me/terms" -> json(terms)
            path.startsWith("/api/v1/me/terms/") -> json(enrollments(path.split("/").let { "${it[5]}.${it[6]}" }))
            request.method == HttpMethod.Post && path == "/api/v1/me/syncs" -> {
                syncBodies += (request.body as TextContent).text
                json("", HttpStatusCode.Accepted)
            }
            path == "/api/v1/me/sync" -> json(if (statuses.size > 1) statuses.removeFirst() else statuses.first())
            else -> error("unexpected $path")
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun onMain(block: suspend TestScope.() -> Unit) = runTest {
    Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
    try {
        block()
    } finally {
        Dispatchers.resetMain()
    }
}

private fun grades(server: Server, block: suspend TestScope.(GradesViewModel) -> Unit) = onMain {
    val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { with(server) { answer(it) } }, pollInterval = 2.seconds)
    viewModel.load().join()
    block(viewModel)
}

@OptIn(ExperimentalCoroutinesApi::class)
class GradesViewModelTest : FunSpec({

    test("opens on the newest term with its grades and the sync status") {
        grades(Server()) { viewModel ->
            val state = viewModel.uiState.value
            state.terms shouldBe listOf(Term(2026, 1), Term(2025, 2), Term(2025, 1))
            state.selected shouldBe Term(2026, 1)
            state.enrollments.map { it.subject } shouldBe listOf("2026.1")
            state.lastSyncedAt shouldBe Instant.parse("2026-11-20T12:00:00Z")
            state.failure.shouldBeNull()
        }
    }

    test("shows the grades of the term the student picks") {
        grades(Server()) { viewModel ->
            viewModel.select(Term(2025, 1)).join()

            viewModel.uiState.value.selected shouldBe Term(2025, 1)
            viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2025.1")
        }
    }

    test("shows no grades before the first sync") {
        grades(Server(terms = "[]", statuses = ArrayDeque(listOf(NEVER_SYNCED)))) { viewModel ->
            viewModel.uiState.value.selected.shouldBeNull()
            viewModel.uiState.value.enrollments.shouldBeEmpty()
            viewModel.uiState.value.lastSyncedAt.shouldBeNull()
        }
    }

    test("asks for a full sync when there is no term yet") {
        val server = Server(terms = "[]", statuses = ArrayDeque(listOf(NEVER_SYNCED)))
        grades(server) { viewModel ->
            viewModel.refresh().join()

            server.syncBodies shouldBe listOf("""{"scope":"full"}""")
        }
    }

    test("syncs the selected term, polls while the sync runs, then reloads the grades") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(pending = true), status(running = true), status(syncedAt = "2026-11-21T09:00:00Z"))))
        grades(server) { viewModel ->
            server.calls.clear()
            val start = testScheduler.currentTime

            viewModel.refresh().join()

            server.syncBodies shouldBe listOf("""{"year":2026,"term":1}""")
            server.calls shouldBe listOf(
                "POST /api/v1/me/syncs",
                "GET /api/v1/me/sync",
                "GET /api/v1/me/sync",
                "GET /api/v1/me/sync",
                "GET /api/v1/me/terms",
                "GET /api/v1/me/terms/2026/1/enrollments",
            )
            testScheduler.currentTime - start shouldBe 4_000
            viewModel.uiState.value.lastSyncedAt shouldBe Instant.parse("2026-11-21T09:00:00Z")
            viewModel.uiState.value.refreshing shouldBe false
        }
    }

    listOf(
        SyncFailureReason.INVALID_CREDENTIAL to "O Siga recusou sua senha. Atualize sua credencial do Siga para voltar a sincronizar",
        SyncFailureReason.SIGA_UNAVAILABLE to "O Siga está fora do ar. Vamos tentar de novo em breve",
        SyncFailureReason.SIGA_CHANGED to "O Siga mudou e não conseguimos ler suas notas",
        SyncFailureReason.UNKNOWN to "Não foi possível sincronizar suas notas",
    ).forEach { (reason, message) ->
        test("tells the sync failed with $reason") {
            val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(running = true), status(reason = reason))))
            grades(server) { viewModel ->
                viewModel.refresh().join()

                viewModel.uiState.value.failure shouldBe reason
                viewModel.uiState.value.message shouldBe message
                viewModel.uiState.value.refreshing shouldBe false
            }
        }
    }

    test("gives up polling after the limit and keeps the grades on screen") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(running = true))))
        grades(server) { viewModel ->
            viewModel.refresh().join()

            server.calls.count { it == "GET /api/v1/me/sync" } shouldBe 1 + GradesViewModel.MAX_POLLS
            viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2026.1")
            viewModel.uiState.value.refreshing shouldBe false
        }
    }

    test("goes back to sign in when the session is gone") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) })
            viewModel.load().join()

            viewModel.uiState.value.signedOut shouldBe true
        }
    }

    test("says the connection failed when the server cannot be reached") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { throw IOException("unreachable") })
            viewModel.load().join()

            viewModel.uiState.value.message shouldBe "Falha de conexão com o servidor"
        }
    }

    test("revokes the session on sign out") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val paths = mutableListOf<String>()
            val viewModel = GradesViewModel(client(tokens) { request -> paths += request.url.encodedPath; json("", HttpStatusCode.NoContent) })

            viewModel.signOut().join()

            paths shouldBe listOf("/api/v1/sessions/revoke")
            tokens.session.shouldBeNull()
            viewModel.uiState.value.signedOut shouldBe true
        }
    }

    test("forgets the session even when the server cannot be reached") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val viewModel = GradesViewModel(client(tokens) { throw IOException("unreachable") })

            viewModel.signOut().join()

            tokens.session.shouldBeNull()
            viewModel.uiState.value.signedOut shouldBe true
        }
    }

    test("flags a rejected credential and clears the flag once a sync succeeds") {
        val server = Server(statuses = ArrayDeque(listOf(status(reason = SyncFailureReason.INVALID_CREDENTIAL), SYNCED)))
        grades(server) { viewModel ->
            viewModel.uiState.value.credentialRejected shouldBe true

            viewModel.load().join()

            viewModel.uiState.value.credentialRejected shouldBe false
        }
    }
})
