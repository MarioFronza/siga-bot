package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.Assessment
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val TERMS = """[{"year":2025,"term":2},{"year":2026,"term":1},{"year":2025,"term":1}]"""
private const val SYNCED = """{"lastSyncedAt":"2026-11-20T12:00:00Z","nextRunAt":"2026-11-20T13:00:00Z","running":false,"pending":false,"attempts":0,"lastErrorReason":null}"""
private const val NEVER_SYNCED = """{"lastSyncedAt":null,"nextRunAt":"2026-11-20T13:00:00Z","running":false,"pending":false,"attempts":0,"lastErrorReason":null}"""

private const val THREE_SUBJECTS = """[
    {"subject":"Banco de Dados","classSection":"A","courseLoad":72,"finalGrade":null,"absences":2,"attendancePercentage":95.0,"result":"Cursando","partialAverage":7.5},
    {"subject":"Ética","classSection":"B","courseLoad":36,"finalGrade":null,"absences":0,"attendancePercentage":null,"result":"Cursando"},
    {"subject":"Cálculo","classSection":"C","courseLoad":72,"finalGrade":null,"absences":6,"attendancePercentage":85.0,"result":"Cursando","partialAverage":8.5}]"""

private fun enrollments(subject: String) =
    """[{"subject":"$subject","classSection":"BAN01","courseLoad":72,"finalGrade":8.5,"absences":2,"attendancePercentage":null,"result":"Aprovado"}]"""

private fun status(pending: Boolean = false, running: Boolean = false, reason: SyncFailureReason? = null, syncedAt: String = "2026-11-20T12:00:00Z") =
    """{"lastSyncedAt":"$syncedAt","nextRunAt":"2026-11-20T13:00:00Z","running":$running,"pending":$pending,"attempts":1,"lastErrorReason":${reason?.let { "\"$it\"" } ?: "null"}}"""

private fun enrollment(subject: String, grade: Double?, result: String) =
    """{"subject":"$subject","classSection":"BAN01","courseLoad":72,"finalGrade":$grade,"absences":0,"attendancePercentage":100.0,"result":"$result"}"""

private class Server(
    var terms: String = TERMS,
    val statuses: ArrayDeque<String> = ArrayDeque(listOf(SYNCED)),
    val enrollments: String? = null,
) {
    val calls = mutableListOf<String>()
    val syncBodies = mutableListOf<String>()
    val enrollmentsGates = mutableMapOf<Term, CompletableDeferred<Unit>>()

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val path = request.url.encodedPath
        calls += "${request.method.value} $path"
        return when {
            path == "/api/v1/me" -> json("""{"id":"u1","email":"ana@edu.udesc.br","fullName":"Ana Souza","roles":["STUDENT"]}""")
            path == "/api/v1/me/terms" -> json(terms)
            path.startsWith("/api/v1/me/terms/") -> {
                enrollmentsGates[path.split("/").let { Term(it[5].toInt(), it[6].toInt()) }]?.await()
                json(enrollments ?: enrollments(path.split("/").let { "${it[5]}.${it[6]}" }))
            }
            request.method == HttpMethod.Post && path == "/api/v1/me/syncs" -> {
                syncBodies += (request.body as TextContent).text
                json("", HttpStatusCode.Accepted)
            }
            path == "/api/v1/me/sync" -> json(if (statuses.size > 1) statuses.removeFirst() else statuses.first())
            else -> error("unexpected $path")
        }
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
            state.firstAccess shouldBe false
        }
    }

    test("opens on the term a notification points to") {
        onMain {
            val server = Server()
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { with(server) { answer(it) } }, opening = Term(2025, 1))

            viewModel.load().join()

            viewModel.uiState.value.selected shouldBe Term(2025, 1)
            viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2025.1")
        }
    }

    test("opens on the newest term when the one asked for is not there") {
        onMain {
            val server = Server()
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { with(server) { answer(it) } }, opening = Term(2019, 2))

            viewModel.load().join()

            viewModel.uiState.value.selected shouldBe Term(2026, 1)
        }
    }

    test("loads the grades the first time the screen opens") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { with(Server()) { answer(it) } })

            viewModel.open().join()

            viewModel.uiState.value.selected shouldBe Term(2026, 1)
        }
    }

    test("opens again without reloading the grades already loaded while no sync runs") {
        val server = Server()
        grades(server) { viewModel ->
            server.calls.clear()

            viewModel.open().join()

            server.calls shouldBe listOf("GET /api/v1/me/sync")
        }
    }

    test("opens again following a sync started elsewhere, then reloads the grades") {
        val server = Server()
        grades(server) { viewModel ->
            server.statuses.addAll(listOf(status(running = true), status(running = true), status(syncedAt = "2026-11-21T09:00:00Z")))
            server.statuses.removeFirst()
            server.calls.clear()

            viewModel.open().join()

            server.calls shouldBe listOf(
                "GET /api/v1/me/sync",
                "GET /api/v1/me/sync",
                "GET /api/v1/me/sync",
                "GET /api/v1/me/terms",
                "GET /api/v1/me/terms/2026/1/enrollments",
            )
            viewModel.uiState.value.lastSyncedAt shouldBe Instant.parse("2026-11-21T09:00:00Z")
            viewModel.uiState.value.refreshing shouldBe false
            viewModel.uiState.value.notice shouldBe "Notas atualizadas"
        }
    }

    test("follows the sync running when the screen loads, as the first sync after sign-up does") {
        val server = Server(statuses = ArrayDeque(listOf(status(pending = true), status(running = true), status(syncedAt = "2026-11-21T09:00:00Z"))))
        grades(server) { viewModel ->
            server.calls.count { it == "GET /api/v1/me/terms" } shouldBe 2
            viewModel.uiState.value.lastSyncedAt shouldBe Instant.parse("2026-11-21T09:00:00Z")
            viewModel.uiState.value.refreshing shouldBe false
        }
    }

    test("opens again reloading while the SIGA password is rejected, to clear the banner once it is fixed") {
        val server = Server(statuses = ArrayDeque(listOf(status(reason = SyncFailureReason.INVALID_CREDENTIAL), SYNCED)))
        grades(server) { viewModel ->
            viewModel.open().join()

            viewModel.uiState.value.credentialRejected shouldBe false
        }
    }

    test("greets the student by first name") {
        grades(Server()) { viewModel ->
            viewModel.uiState.value.firstName shouldBe "Ana"
        }
    }

    test("averages the graded enrollments and counts them by result") {
        val server = Server(
            enrollments = listOf(
                enrollment("Banco de Dados", 9.2, "Aprovado"),
                enrollment("Compiladores", 4.3, "Reprovado por nota"),
                enrollment("Redes", null, "Reprovado por frequência"),
                enrollment("Sistemas Distribuídos", null, "Cursando"),
                enrollment("Grafos", 8.5, "Aprovado"),
            ).joinToString(",", "[", "]"),
        )
        grades(server) { viewModel ->
            viewModel.uiState.value.average shouldBe (9.2 + 4.3 + 8.5) / 3
            viewModel.uiState.value.standings shouldBe mapOf(Standing.Passed to 2, Standing.Failed to 2, Standing.InProgress to 1)
        }
    }

    test("has no average while no enrollment has a grade") {
        grades(Server(enrollments = "[${enrollment("Redes", null, "Cursando")}]")) { viewModel ->
            viewModel.uiState.value.average.shouldBeNull()
        }
    }

    test("is a first access only once the load finds no term") {
        onMain {
            val server = Server(terms = "[]", statuses = ArrayDeque(listOf(NEVER_SYNCED)))
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { with(server) { answer(it) } })
            viewModel.uiState.value.firstAccess shouldBe false

            viewModel.load().join()

            viewModel.uiState.value.firstAccess shouldBe true
        }
    }

    test("reads the SIGA result as a standing") {
        standingOf("Aprovado") shouldBe Standing.Passed
        standingOf("Reprovado por nota") shouldBe Standing.Failed
        standingOf("Reprovado por frequência") shouldBe Standing.Failed
        standingOf("Cursando") shouldBe Standing.InProgress
        standingOf("Trancado") shouldBe Standing.Other
    }

    test("writes grades with one decimal and a comma") {
        formatGrade(7.333) shouldBe "7,3"
        formatGrade(7.25) shouldBe "7,3"
        formatGrade(10.0) shouldBe "10,0"
        formatGrade(0.04) shouldBe "0,0"
    }

    test("writes assessment dates as day, month and year") {
        formatDate("2026-03-10") shouldBe "10/03/2026"
    }

    test("compares an assessment grade with the class average as written on screen") {
        fun assessment(grade: Double?, classAverage: Double?) = Assessment("T1", "Trabalho 1", "2026-03-10", grade, classAverage)

        assessment(8.0, 6.9).versusClass shouldBe Versus.Above
        assessment(7.0, 7.5).versusClass shouldBe Versus.Below
        assessment(7.46, 7.5).versusClass shouldBe Versus.Even
        assessment(null, 7.5).versusClass.shouldBeNull()
        assessment(7.0, null).versusClass.shouldBeNull()
    }

    test("describes a graded assessment above the class for screen readers") {
        describe(Assessment("T2", "Trabalho 2", "2026-04-14", 8.0, 6.9)) shouldBe
            "Trabalho 2 (T2), 14/04/2026. Sua nota 8,0. Média da turma 6,9, acima da turma"
    }

    test("describes a pending assessment without a date") {
        describe(Assessment("T3", "Prova 3", null, null, null)) shouldBe "Prova 3 (T3). Nota pendente"
    }

    test("describes a graded assessment without a class average") {
        describe(Assessment("A1", "Apresentação", "2026-05-02", 9.0, null)) shouldBe "Apresentação (A1), 02/05/2026. Sua nota 9,0"
    }

    test("describes an assessment without a code") {
        describe(Assessment("", "Trabalho 1", "2026-03-10", 7.0, 7.5)) shouldBe
            "Trabalho 1, 10/03/2026. Sua nota 7,0. Média da turma 7,5, abaixo da turma"
    }

    test("finds a subject of the selected term with its partial average and assessments") {
        val server = Server(
            enrollments = """[{"subject":"Banco de Dados","classSection":"BAN01","courseLoad":72,"finalGrade":null,"absences":2,"attendancePercentage":95.0,"result":"Cursando","partialAverage":7.5,
                "assessments":[{"code":"T1","name":"Trabalho 1","date":"2026-03-10","grade":7.0,"classAverage":7.5},{"code":"T2","name":"Trabalho 2","date":"2026-04-14","grade":8.0,"classAverage":6.9}]}]""",
        )
        grades(server) { viewModel ->
            val enrollment = viewModel.uiState.value.enrollment(Term(2026, 1), "Banco de Dados", "BAN01")

            enrollment?.partialAverage shouldBe 7.5
            enrollment?.assessments?.map { it.name } shouldBe listOf("Trabalho 1", "Trabalho 2")
            viewModel.uiState.value.enrollment(Term(2025, 1), "Banco de Dados", "BAN01").shouldBeNull()
        }
    }

    test("focuses a subject beside the list and clears it") {
        grades(Server()) { viewModel ->
            viewModel.focus(SubjectDetail(2026, 1, "2026.1", "BAN01"))
            viewModel.uiState.value.focusedEnrollment?.subject shouldBe "2026.1"

            viewModel.focus(null)
            viewModel.uiState.value.focusedEnrollment.shouldBeNull()
        }
    }

    test("keeps a subject focused before its term is picked, as a deep link does") {
        grades(Server()) { viewModel ->
            viewModel.focus(SubjectDetail(2025, 1, "2025.1", "BAN01"))
            viewModel.select(Term(2025, 1)).join()

            viewModel.uiState.value.focusedEnrollment?.subject shouldBe "2025.1"
        }
    }

    test("lands on a deep linked subject picked while the grades load") {
        val server = Server()
        val termsAsked = CompletableDeferred<Unit>()
        val terms = CompletableDeferred<Unit>()
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { request ->
                if (request.url.encodedPath == "/api/v1/me/terms") {
                    termsAsked.complete(Unit)
                    terms.await()
                }
                with(server) { answer(request) }
            })
            val loading = viewModel.load()
            termsAsked.await()
            viewModel.focus(SubjectDetail(2025, 1, "2025.1", "BAN01"))
            viewModel.select(Term(2025, 1)).join()
            terms.complete(Unit)
            loading.join()

            viewModel.uiState.value.focusedEnrollment?.subject shouldBe "2025.1"
        }
    }

    test("clears the focused subject when the student picks another term") {
        grades(Server()) { viewModel ->
            viewModel.focus(SubjectDetail(2026, 1, "2026.1", "BAN01"))
            viewModel.select(Term(2025, 1)).join()
            viewModel.select(Term(2026, 1)).join()

            viewModel.uiState.value.focusedEnrollment.shouldBeNull()
        }
    }

    test("sums up the term with the partial averages and attendance available") {
        grades(Server(enrollments = THREE_SUBJECTS)) { viewModel ->
            viewModel.uiState.value.partialAverage shouldBe 8.0
            viewModel.uiState.value.attendance shouldBe 90.0
        }
    }

    test("shows the focused subject, or the first one while none is focused") {
        grades(Server(enrollments = THREE_SUBJECTS)) { viewModel ->
            viewModel.uiState.value.shown?.subject shouldBe "Banco de Dados"

            viewModel.focus(SubjectDetail(2026, 1, "Cálculo", "C"))
            viewModel.uiState.value.shown?.subject shouldBe "Cálculo"
        }
    }

    test("shows the grades of the term the student picks") {
        grades(Server()) { viewModel ->
            viewModel.select(Term(2025, 1)).join()

            viewModel.uiState.value.selected shouldBe Term(2025, 1)
            viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2025.1")
        }
    }

    test("is loading while the picked term loads") {
        val server = Server()
        grades(server) { viewModel ->
            val response = CompletableDeferred<Unit>().also { server.enrollmentsGates[Term(2025, 1)] = it }
            val picking = viewModel.select(Term(2025, 1))
            testScheduler.runCurrent()

            viewModel.uiState.value.loading shouldBe true

            response.complete(Unit)
            picking.join()
            viewModel.uiState.value.loading shouldBe false
        }
    }

    test("forgets the grades of the previous term when the picked one fails to load") {
        val server = Server(enrollments = "[${enrollment("Banco de Dados", 9.2, "Aprovado")}]")
        grades(server) { viewModel ->
            server.enrollmentsGates[Term(2025, 1)] = CompletableDeferred<Unit>().apply { completeExceptionally(IOException("unreachable")) }

            viewModel.select(Term(2025, 1)).join()

            viewModel.uiState.value.enrollment(Term(2025, 1), "Banco de Dados", "BAN01").shouldBeNull()
        }
    }

    test("keeps the grades of the last picked term when an earlier pick answers late") {
        val server = Server()
        grades(server) { viewModel ->
            val late = CompletableDeferred<Unit>().also { server.enrollmentsGates[Term(2025, 1)] = it }
            val earlier = viewModel.select(Term(2025, 1))
            testScheduler.runCurrent()

            viewModel.select(Term(2025, 2)).join()
            late.complete(Unit)
            earlier.join()

            viewModel.uiState.value.selected shouldBe Term(2025, 2)
            viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2025.2")
        }
    }

    test("stays loading the last picked term when an earlier pick answers first") {
        val server = Server()
        grades(server) { viewModel ->
            val earlierResponse = CompletableDeferred<Unit>().also { server.enrollmentsGates[Term(2025, 1)] = it }
            val laterResponse = CompletableDeferred<Unit>().also { server.enrollmentsGates[Term(2025, 2)] = it }
            val earlier = viewModel.select(Term(2025, 1))
            testScheduler.runCurrent()
            val later = viewModel.select(Term(2025, 2))
            testScheduler.runCurrent()

            earlierResponse.complete(Unit)
            earlier.join()

            viewModel.uiState.value.loading shouldBe true
            laterResponse.complete(Unit)
            later.join()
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

    test("syncs every term on request even with a term selected") {
        val server = Server()
        grades(server) { viewModel ->
            viewModel.refresh(everyTerm = true).join()

            server.syncBodies shouldBe listOf("""{"scope":"full"}""")
            viewModel.uiState.value.selected shouldBe Term(2026, 1)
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
        SyncFailureReason.SIGA_UNAVAILABLE to "O SIGA está fora do ar",
        SyncFailureReason.SIGA_CHANGED to "O SIGA mudou e não conseguimos ler suas notas",
        SyncFailureReason.UNKNOWN to "Não foi possível buscar suas notas",
    ).forEach { (reason, message) ->
        test("tells the sync failed with $reason and keeps the grades") {
            val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(running = true), status(reason = reason))))
            grades(server) { viewModel ->
                viewModel.refresh().join()

                viewModel.uiState.value.failure shouldBe reason
                viewModel.uiState.value.message shouldBe message
                viewModel.uiState.value.enrollments.map { it.subject } shouldBe listOf("2026.1")
                viewModel.uiState.value.notice.shouldBeNull()
                viewModel.uiState.value.refreshing shouldBe false
            }
        }
    }

    test("flags a rejected password without a toast") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(reason = SyncFailureReason.INVALID_CREDENTIAL))))
        grades(server) { viewModel ->
            viewModel.refresh().join()

            viewModel.uiState.value.credentialRejected shouldBe true
            viewModel.uiState.value.message.shouldBeNull()
        }
    }

    test("tells which term is syncing while it runs") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(pending = true), SYNCED)))
        grades(server) { viewModel ->
            val sync = viewModel.refresh()
            testScheduler.runCurrent()

            viewModel.uiState.value.refreshing shouldBe true
            viewModel.uiState.value.syncingTerm shouldBe Term(2026, 1)

            sync.join()
            viewModel.uiState.value.syncingTerm.shouldBeNull()
        }
    }

    test("tells no single term is syncing when every term is") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(pending = true), SYNCED)))
        grades(server) { viewModel ->
            val sync = viewModel.refresh(everyTerm = true)
            testScheduler.runCurrent()

            viewModel.uiState.value.refreshing shouldBe true
            viewModel.uiState.value.syncingTerm.shouldBeNull()
            sync.join()
        }
    }

    test("tells the grades are up to date once a sync finishes, until the notice is shown") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(running = true), SYNCED)))
        grades(server) { viewModel ->
            viewModel.uiState.value.notice.shouldBeNull()

            viewModel.refresh().join()
            viewModel.uiState.value.notice shouldBe "Notas atualizadas"

            viewModel.noticeShown()
            viewModel.uiState.value.notice.shouldBeNull()
        }
    }

    test("forgets a message once it is shown") {
        val server = Server(statuses = ArrayDeque(listOf(SYNCED, status(running = true), status(reason = SyncFailureReason.SIGA_UNAVAILABLE))))
        grades(server) { viewModel ->
            viewModel.refresh().join()

            viewModel.messageShown()

            viewModel.uiState.value.message.shouldBeNull()
            viewModel.uiState.value.failure shouldBe SyncFailureReason.SIGA_UNAVAILABLE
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

    test("says the session expired when it is gone") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) })
            viewModel.load().join()

            viewModel.uiState.value.sessionExpired shouldBe true
        }
    }

    test("says the session expired when a picked term is refused") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) })

            viewModel.select(Term(2026, 1)).join()

            viewModel.uiState.value.sessionExpired shouldBe true
        }
    }

    test("says the connection failed when the server cannot be reached") {
        onMain {
            val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { throw IOException("unreachable") })
            viewModel.load().join()

            viewModel.uiState.value.message shouldBe "Falha de conexão com o servidor"
            viewModel.uiState.value.firstAccess shouldBe false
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
