package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode

class SignUpViewModelTest : FunSpec({
    val preferences = MemoryPreferences()
    onTestMainDispatcher()

    fun SignUpViewModel.fill() = apply {
        onEmail("ana@test.com")
        onPassword("app-password")
        onCpf("000.000.000-00")
        onSigaPassword("siga-password")
    }

    test("signs up, then signs in with the same credentials") {
        val tokens = MemoryTokenStore()
        val bodies = mutableMapOf<String, String>()
        val viewModel = SignUpViewModel(
            client(tokens) { request ->
                bodies[request.url.encodedPath] = request.body.toByteArray().decodeToString()
                when (request.url.encodedPath) {
                    "/api/v1/users" -> json(USER, HttpStatusCode.Created)
                    else -> json(ApiJson.encodeToString(session))
                }
            },
            preferences,
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.signedIn shouldBe true
        tokens.session shouldBe session
        bodies["/api/v1/users"] shouldBe
            """{"email":"ana@test.com","password":"app-password","sigaCredential":{"cpf":"000.000.000-00","password":"siga-password"}}"""
        bodies["/api/v1/sessions"] shouldBe """{"email":"ana@test.com","password":"app-password"}"""
        preferences[LAST_EMAIL] shouldBe "ana@test.com"
    }

    test("shows the error of every invalid field") {
        val viewModel = SignUpViewModel(
            client(MemoryTokenStore()) {
                json(
                    """{"status":400,"errors":[{"field":"email","message":"must be a well-formed email address"},{"field":"sigaCredential.cpf","message":"must not be blank"}]}""",
                    HttpStatusCode.BadRequest,
                )
            },
            preferences,
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(
            errors = mapOf(Field.Email to "must be a well-formed email address", Field.Cpf to "must not be blank"),
        )
    }

    test("points at the CPF another student registered") {
        val viewModel = SignUpViewModel(
            client(MemoryTokenStore()) {
                json(
                    """{"type":"urn:siga-bot:problem:siga-credential-already-registered","status":409,"field":"cpf"}""",
                    HttpStatusCode.Conflict,
                )
            },
            preferences,
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(errors = mapOf(Field.Cpf to "Este CPF já está cadastrado"))
        viewModel.uiState.value.signedIn shouldBe false
    }

    test("points at an email already registered") {
        val viewModel = SignUpViewModel(
            client(MemoryTokenStore()) { json("""{"status":409,"field":"email"}""", HttpStatusCode.Conflict) },
            preferences,
        ).fill()

        viewModel.submit().join()

        viewModel.uiState.value.feedback shouldBe Feedback(errors = mapOf(Field.Email to "Este e-mail já está cadastrado"))
    }
})
