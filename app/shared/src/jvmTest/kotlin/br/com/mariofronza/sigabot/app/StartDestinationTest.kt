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

    test("starts on the new password screen when opened from a reset link") {
        startDestination(MemoryTokenStore(session), resetToken = "abc") shouldBe NewPassword("abc")
    }
})
