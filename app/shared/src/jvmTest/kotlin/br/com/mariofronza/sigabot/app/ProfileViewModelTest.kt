package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import java.io.IOException

private const val ANA = """{"id":"u1","email":"ana@edu.udesc.br","fullName":"Ana Souza","roles":["STUDENT"]}"""

class ProfileViewModelTest : FunSpec({

    test("shows the name and email of the student") {
        onMain {
            val viewModel = ProfileViewModel(client(MemoryTokenStore(session)) { json(ANA) })

            viewModel.load().join()

            viewModel.uiState.value.fullName shouldBe "Ana Souza"
            viewModel.uiState.value.email shouldBe "ana@edu.udesc.br"
        }
    }

    test("says the session expired when it is gone") {
        onMain {
            val viewModel = ProfileViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) })

            viewModel.load().join()

            viewModel.uiState.value.sessionExpired shouldBe true
        }
    }

    test("asks for a sync of every term") {
        onMain {
            val bodies = mutableListOf<String>()
            val viewModel = ProfileViewModel(
                client(MemoryTokenStore(session)) { request ->
                    bodies += (request.body as TextContent).text
                    json("", HttpStatusCode.Accepted)
                },
            )

            viewModel.syncAll().join()

            bodies shouldBe listOf("""{"scope":"full"}""")
            viewModel.uiState.value.syncsRequested shouldBe 1
        }
    }

    test("tells when the sync request is rate limited") {
        onMain {
            val viewModel = ProfileViewModel(
                client(MemoryTokenStore(session)) { json("""{"status":429}""", HttpStatusCode.TooManyRequests, HttpHeaders.RetryAfter to "30") },
            )

            viewModel.syncAll().join()

            viewModel.uiState.value.message shouldBe "Muitas tentativas. Tente em 30s"
            viewModel.uiState.value.syncsRequested shouldBe 0
        }
    }

    test("revokes the session on sign out") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val paths = mutableListOf<String>()
            val viewModel = ProfileViewModel(client(tokens) { request -> paths += request.url.encodedPath; json("", HttpStatusCode.NoContent) })

            viewModel.signOut().join()

            paths shouldBe listOf("/api/v1/sessions/revoke")
            tokens.session.shouldBeNull()
            viewModel.uiState.value.signedOut shouldBe true
        }
    }

    test("forgets the session even when the server cannot be reached") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val viewModel = ProfileViewModel(client(tokens) { throw IOException("unreachable") })

            viewModel.signOut().join()

            tokens.session.shouldBeNull()
            viewModel.uiState.value.signedOut shouldBe true
        }
    }
})
