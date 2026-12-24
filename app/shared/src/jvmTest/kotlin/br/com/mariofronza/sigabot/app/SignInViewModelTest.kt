package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private fun signIn(
    tokens: MemoryTokenStore = MemoryTokenStore(),
    preferences: DevicePreferences = MemoryPreferences(),
    answer: suspend MockRequestHandleScope.() -> HttpResponseData,
) = SignInViewModel(client(tokens) { answer() }, preferences).apply {
    onEmail(" ana@test.com ")
    onPassword("app-password")
}

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest : FunSpec({

    test("signs in and keeps the session") {
        onMain {
            val tokens = MemoryTokenStore()
            val viewModel = signIn(tokens) { json(ApiJson.encodeToString(session)) }

            viewModel.submit().join()

            viewModel.uiState.value.signedIn shouldBe true
            tokens.session shouldBe session
        }
    }

    test("starts with the email of the last sign in") {
        onMain {
            val preferences = MemoryPreferences()
            signIn(preferences = preferences) { json(ApiJson.encodeToString(session)) }.submit().join()

            val next = SignInViewModel(client(MemoryTokenStore()) { error("no request expected") }, preferences)

            next.uiState.value.email shouldBe "ana@test.com"
        }
    }

    test("says under the password that the credentials are wrong on 401") {
        onMain {
            val viewModel = signIn { json("""{"status":401}""", HttpStatusCode.Unauthorized) }

            viewModel.submit().join()

            viewModel.uiState.value.feedback shouldBe Feedback(errors = mapOf(Field.Password to "E-mail ou senha incorretos"))
            viewModel.uiState.value.signedIn shouldBe false
        }
    }

    test("tells a rate-limited client when to retry") {
        onMain {
            val viewModel = signIn { json("""{"status":429}""", HttpStatusCode.TooManyRequests, HttpHeaders.RetryAfter to "42") }

            viewModel.submit().join()

            viewModel.uiState.value.feedback.message shouldBe "Muitas tentativas. Tente em 42s"
        }
    }

    test("keeps sign in blocked until Retry-After runs out") {
        onMain {
            val viewModel = signIn { json("""{"status":429}""", HttpStatusCode.TooManyRequests, HttpHeaders.RetryAfter to "42") }

            viewModel.submit().join()
            viewModel.uiState.value.retryIn shouldBe 42

            advanceTimeBy(1.seconds)
            runCurrent()
            viewModel.uiState.value.retryIn shouldBe 41

            advanceTimeBy(41.seconds)
            runCurrent()
            viewModel.uiState.value.retryIn.shouldBeNull()
        }
    }

    test("says the server is unavailable on a server error") {
        onMain {
            val viewModel = signIn { json("""{"status":500}""", HttpStatusCode.InternalServerError) }

            viewModel.submit().join()

            viewModel.uiState.value.feedback.message shouldBe "Servidor indisponível, tente novamente mais tarde"
            viewModel.messageShown()
            viewModel.uiState.value.feedback.message.shouldBeNull()
        }
    }

    test("says the connection failed when the server cannot be reached") {
        onMain {
            val viewModel = signIn { throw IOException("unreachable") }

            viewModel.submit().join()

            viewModel.uiState.value.feedback.message shouldBe "Falha de conexão com o servidor"
            viewModel.uiState.value.submitting shouldBe false
        }
    }
})
