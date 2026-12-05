package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.IOException

class SignInViewModelTest : FunSpec({
    onTestMainDispatcher()

    fun signIn(tokens: MemoryTokenStore = MemoryTokenStore(), answer: suspend io.ktor.client.engine.mock.MockRequestHandleScope.() -> io.ktor.client.request.HttpResponseData) =
        SignInViewModel(client(tokens) { answer() }).apply {
            onEmail(" ana@test.com ")
            onPassword("app-password")
        }

    test("signs in and keeps the session") {
        val tokens = MemoryTokenStore()
        val viewModel = signIn(tokens) { json(ApiJson.encodeToString(session)) }

        viewModel.submit().join()

        viewModel.uiState.value.signedIn shouldBe true
        tokens.session shouldBe session
    }

    test("says the credentials are wrong on 401") {
        val viewModel = signIn { json("""{"status":401}""", HttpStatusCode.Unauthorized) }

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(message = "E-mail ou senha incorretos")
        viewModel.uiState.value.signedIn shouldBe false
    }

    test("tells a rate-limited client when to retry") {
        val viewModel = signIn { json("""{"status":429}""", HttpStatusCode.TooManyRequests, HttpHeaders.RetryAfter to "42") }

        viewModel.submit().join()

        viewModel.uiState.value.feedback.message shouldBe "Muitas tentativas. Tente novamente em 42 segundos"
    }

    test("says the server is unavailable on a server error") {
        val viewModel = signIn { json("""{"status":500}""", HttpStatusCode.InternalServerError) }

        viewModel.submit().join()

        viewModel.uiState.value.feedback.message shouldBe "Servidor indisponível, tente novamente mais tarde"
    }

    test("says the connection failed when the server cannot be reached") {
        val viewModel = signIn { throw IOException("unreachable") }

        viewModel.submit().join()

        viewModel.uiState.value.feedback.message shouldBe "Falha de conexão com o servidor"
        viewModel.uiState.value.submitting shouldBe false
    }
})
