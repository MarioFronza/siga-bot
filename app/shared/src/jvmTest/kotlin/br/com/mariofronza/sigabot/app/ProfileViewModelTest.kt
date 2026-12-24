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
            viewModel.uiState.value.notice shouldBe "Buscando todos os períodos no SIGA"
            viewModel.noticeShown()
            viewModel.uiState.value.notice.shouldBeNull()
        }
    }

    test("tells when the sync request is rate limited") {
        onMain {
            val viewModel = ProfileViewModel(
                client(MemoryTokenStore(session)) { json("""{"status":429}""", HttpStatusCode.TooManyRequests, HttpHeaders.RetryAfter to "30") },
            )

            viewModel.syncAll().join()

            viewModel.uiState.value.message shouldBe "Muitas tentativas. Tente em 30s"
            viewModel.uiState.value.notice.shouldBeNull()
            viewModel.messageShown()
            viewModel.uiState.value.message.shouldBeNull()
        }
    }

    test("deletes the account with the password and signs out of push") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val push = RecordingPush()
            val requests = mutableListOf<String>()
            val viewModel = ProfileViewModel(
                client(tokens) { request ->
                    requests += "${request.method.value} ${request.url.encodedPath} ${(request.body as TextContent).text}"
                    json("", HttpStatusCode.NoContent)
                },
                push,
            )

            viewModel.deleteAccount("secret").join()

            requests shouldBe listOf("""DELETE /api/v1/me {"password":"secret"}""")
            tokens.session.shouldBeNull()
            push.events shouldBe listOf("logout")
            viewModel.uiState.value.signedOut shouldBe true
            viewModel.uiState.value.deleting shouldBe false
        }
    }

    test("keeps the account and says the password is wrong") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val viewModel = ProfileViewModel(
                client(tokens) {
                    json("""{"status":403,"errors":[{"field":"password","message":"Wrong password"}]}""", HttpStatusCode.Forbidden)
                },
            )

            viewModel.deleteAccount("wrong").join()

            viewModel.uiState.value.deleteFeedback.errors shouldBe mapOf(Field.Password to "Senha incorreta")
            viewModel.uiState.value.signedOut shouldBe false
            tokens.session shouldBe session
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
