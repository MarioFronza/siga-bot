package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordResetViewModelTest : FunSpec({

    val calls = mutableListOf<String>()
    beforeTest { calls.clear() }

    fun record(request: HttpRequestData) {
        calls += "${request.method.value} ${request.url.encodedPath} ${(request.body as? TextContent)?.text.orEmpty()}"
    }

    fun forgot(status: HttpStatusCode = HttpStatusCode.Accepted) =
        ForgotPasswordViewModel(client(MemoryTokenStore()) { record(it); respond("", status) }, email = " ana@test.com ")

    fun newPassword(tokens: MemoryTokenStore = MemoryTokenStore(), answer: suspend MockRequestHandleScope.() -> HttpResponseData) =
        NewPasswordViewModel(client(tokens) { record(it); answer() }, token = "abc")

    test("sends the reset link and shows where it went") {
        onMain {
            val viewModel = forgot()

            viewModel.submit().join()

            calls shouldBe listOf("POST /api/v1/password-resets {\"email\":\"ana@test.com\"}")
            viewModel.uiState.value.sentTo shouldBe "ana@test.com"
        }
    }

    test("lets the link be sent again only after the countdown") {
        onMain {
            val viewModel = forgot()
            viewModel.submit().join()
            runCurrent()

            viewModel.uiState.value.resendIn shouldBe 60
            advanceTimeBy(60.seconds)
            runCurrent()
            viewModel.uiState.value.resendIn.shouldBeNull()
        }
    }

    test("asks for the email before sending") {
        onMain {
            val viewModel = forgot().apply { onEmail(" ") }

            viewModel.submit().join()

            calls.shouldBeEmpty()
            viewModel.uiState.value.feedback.errors[Field.Email] shouldBe "Informe seu e-mail"
        }
    }

    test("saves the new password with the token from the link") {
        onMain {
            val tokens = MemoryTokenStore(session)
            val viewModel = newPassword(tokens) { respond("", HttpStatusCode.NoContent) }.apply { onPassword("new-password") }

            viewModel.submit().join()

            tokens.session.shouldBeNull()
            calls shouldBe listOf("PUT /api/v1/password-resets/abc {\"password\":\"new-password\"}")
            viewModel.uiState.value.saved shouldBe true
        }
    }

    test("asks for at least 8 characters before calling the server") {
        onMain {
            val viewModel = newPassword { respond("", HttpStatusCode.NoContent) }.apply { onPassword("short") }

            viewModel.submit().join()

            calls.shouldBeEmpty()
            viewModel.uiState.value.feedback.errors[Field.Password] shouldBe "Use pelo menos 8 caracteres"
        }
    }

    test("tells the link expired on 410") {
        onMain {
            val viewModel = newPassword { json("""{"status":410,"detail":"expired"}""", HttpStatusCode.Gone) }.apply { onPassword("new-password") }

            viewModel.submit().join()

            viewModel.uiState.value.expired shouldBe true
            viewModel.uiState.value.saved shouldBe false
        }
    }
})
