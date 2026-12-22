package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StartDestinationTest : FunSpec({
    test("starts on sign in without a session") {
        startDestination(MemoryTokenStore()) shouldBe SignIn
    }

    test("starts on home with a stored session") {
        startDestination(MemoryTokenStore(session)) shouldBe Home()
    }
})
