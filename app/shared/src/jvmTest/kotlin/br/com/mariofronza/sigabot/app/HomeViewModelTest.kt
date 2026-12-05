package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode
import java.io.IOException

class HomeViewModelTest : FunSpec({
    onTestMainDispatcher()

    test("shows the server the app talks to") {
        HomeViewModel(client(MemoryTokenStore()) { error("no call") }, "https://siga.example.com")
            .uiState.value shouldBe HomeState("https://siga.example.com")
    }

    test("revokes the session on sign out") {
        val tokens = MemoryTokenStore(session)
        val paths = mutableListOf<String>()
        val viewModel = HomeViewModel(client(tokens) { request -> paths += request.url.encodedPath; json("", HttpStatusCode.NoContent) }, "url")

        viewModel.signOut().join()

        paths shouldBe listOf("/api/v1/sessions/revoke")
        tokens.session.shouldBeNull()
        viewModel.uiState.value.signedOut shouldBe true
    }

    test("forgets the session even when the server cannot be reached") {
        val tokens = MemoryTokenStore(session)
        val viewModel = HomeViewModel(client(tokens) { throw IOException("unreachable") }, "url")

        viewModel.signOut().join()

        tokens.session.shouldBeNull()
        viewModel.uiState.value.signedOut shouldBe true
    }
})
