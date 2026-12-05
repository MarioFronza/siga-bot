package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class HomeViewModelTest : FunSpec({
    test("shows the server the app talks to") {
        HomeViewModel("https://siga.example.com").uiState.value shouldBe HomeState("https://siga.example.com")
    }
})
