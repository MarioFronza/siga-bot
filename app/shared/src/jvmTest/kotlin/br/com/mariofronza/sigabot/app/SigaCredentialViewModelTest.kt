package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

class SigaCredentialViewModelTest : FunSpec({
    onTestMainDispatcher()

    fun SigaCredentialViewModel.fill() = apply {
        onCpf(" 000.000.000-00 ")
        onPassword("new-siga-password")
    }

    test("replaces the SIGA credential") {
        var sent = ""
        val viewModel = SigaCredentialViewModel(
            client(MemoryTokenStore(session)) { request ->
                request.method shouldBe HttpMethod.Put
                request.url.encodedPath shouldBe "/api/v1/me/siga-credential"
                sent = request.body.toByteArray().decodeToString()
                json("", HttpStatusCode.NoContent)
            },
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.saved shouldBe true
        sent shouldBe """{"cpf":"000.000.000-00","password":"new-siga-password"}"""
    }

    test("points at the CPF another student registered") {
        val viewModel = SigaCredentialViewModel(
            client(MemoryTokenStore(session)) {
                json("""{"status":409,"field":"cpf"}""", HttpStatusCode.Conflict)
            },
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(errors = mapOf(Field.Cpf to "Este CPF já está cadastrado"))
        viewModel.uiState.value.saved shouldBe false
    }

    test("shows the error of every invalid field") {
        val viewModel = SigaCredentialViewModel(
            client(MemoryTokenStore(session)) {
                json(
                    """{"status":400,"errors":[{"field":"cpf","message":"must not be blank"},{"field":"password","message":"must not be blank"}]}""",
                    HttpStatusCode.BadRequest,
                )
            },
        )

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(
            errors = mapOf(Field.Cpf to "must not be blank", Field.SigaPassword to "must not be blank"),
        )
    }

    test("says the session expired when it is gone") {
        val viewModel = SigaCredentialViewModel(
            client(MemoryTokenStore(session)) { json("""{"status":401}""", HttpStatusCode.Unauthorized) },
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.sessionExpired shouldBe true
    }
})
